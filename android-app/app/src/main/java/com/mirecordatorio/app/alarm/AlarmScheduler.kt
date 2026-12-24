package com.mirecordatorio.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mirecordatorio.app.data.AppSettings
import com.mirecordatorio.app.data.ReminderEntity
import com.mirecordatorio.app.data.SettingsRepository

/**
 * Programa y cancela alarmas exactas con [AlarmManager].
 *
 * Por qué exacta: un medicamento a las 08:00 no puede depender de una ventana
 * de ±15 minutos del sistema (Doze). [setExactAndAllowWhileIdle] despierta el
 * CPU a la hora exacta incluso con el teléfono bloqueado o en reposo.
 *
 * Tres alarmas por recordatorio, con requestCode distinto para que no se
 * pisen: la principal (id*10+1), el aviso previo si está activado (+8) y un
 * posponer puntual (+2, sin tocar la hora guardada).
 *
 * Permiso (Android 12+): acceso especial "Alarmas y recordatorios"
 * ([android.Manifest.permission.SCHEDULE_EXACT_ALARM]). Se consulta con
 * [canScheduleExactAlarms] antes de programar; la UI lo advierte en grande.
 */
class AlarmScheduler(context: Context) {

    private val appContext = context.applicationContext
    private val alarmManager =
        appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val settings: AppSettings by lazy { SettingsRepository(appContext).loadOnce() }

    fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    /** Programa la alarma principal (hora efectiva) y el aviso previo si toca. */
    fun schedule(reminder: ReminderEntity): Boolean {
        if (!reminder.isEnabled) return false
        val effective = reminder.effectiveTriggerAtMillis
        val mainOk = scheduleAt(reminder, effective, Kind.MAIN)
        if (reminder.snoozedUntilMillis == null && settings.preAlertMinutes > 0) {
            val preAt = effective - settings.preAlertMinutes * 60_000L
            if (preAt > System.currentTimeMillis()) {
                scheduleAt(reminder, preAt, Kind.PRE_ALERT)
            }
        }
        return mainOk
    }

    /**
     * Posponer [minutes] desde ahora SIN tocar la hora guardada.
     * Usa requestCode propio: la alarma diaria de mañana sigue intacta.
     */
    fun scheduleSnooze(reminder: ReminderEntity, minutes: Int): Boolean =
        scheduleAt(
            reminder = reminder,
            triggerAtMillis = System.currentTimeMillis() + minutes * 60_000L,
            kind = Kind.SNOOZE
        )

    fun scheduleAt(reminder: ReminderEntity, triggerAtMillis: Long, kind: Kind): Boolean {
        if (!reminder.isEnabled || !canScheduleExactAlarms()) return false
        return try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                createPendingIntent(reminder, kind)
            )
            true
        } catch (security: SecurityException) {
            // Permiso revocado entre la comprobación y la llamada: no crashear.
            false
        }
    }

    /** Cancela principal, previo y un posible posponer de este recordatorio. */
    fun cancel(reminder: ReminderEntity) {
        try {
            alarmManager.cancel(createPendingIntent(reminder, Kind.MAIN))
            alarmManager.cancel(createPendingIntent(reminder, Kind.PRE_ALERT))
            alarmManager.cancel(createPendingIntent(reminder, Kind.SNOOZE))
        } catch (security: SecurityException) {
            // Sin permiso ya no quedan alarmas exactas que cancelar.
        }
    }

    enum class Kind(val offset: Int) {
        MAIN(1), SNOOZE(2), PRE_ALERT(8)
    }

    private fun createPendingIntent(reminder: ReminderEntity, kind: Kind): PendingIntent {
        // Los datos viajan en el intent: al sonar, el receptor actúa al instante
        // (notificación y voz) sin esperar a abrir la base de datos.
        val intent = Intent(appContext, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(AlarmReceiver.EXTRA_TITLE, reminder.title)
            putExtra(AlarmReceiver.EXTRA_DESCRIPTION, reminder.description)
            putExtra(AlarmReceiver.EXTRA_PHONE_NUMBER, reminder.phoneNumber)
            putExtra(AlarmReceiver.EXTRA_SPOKEN_TEXT, reminder.spokenText())
            putExtra(AlarmReceiver.EXTRA_CATEGORY_KEY, reminder.categoryKey)
            putExtra(AlarmReceiver.EXTRA_IS_IMPORTANT, reminder.isImportant)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, kind == Kind.SNOOZE)
            putExtra(AlarmReceiver.EXTRA_IS_PRE_ALERT, kind == Kind.PRE_ALERT)
            putExtra(AlarmReceiver.EXTRA_OCCURRENCE_AT, reminder.nextTriggerAtMillis)
        }
        val requestCode = (reminder.id * 10 + kind.offset).toInt()
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
