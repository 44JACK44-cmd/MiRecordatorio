package com.mirecordatorio.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mirecordatorio.app.data.ReminderManager
import com.mirecordatorio.app.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Recibe la alarma exacta, el aviso previo y las acciones de la notificación.
 *
 * Al disparar ([ACTION_TRIGGER]) no espera a la base de datos: los datos viajan
 * en los extras de la alarma, publica la notificación de alta prioridad al
 * instante y arranca el servicio de voz. Los botones sí tocan Room, por eso
 * usan goAsync() para darles tiempo.
 *
 * Horario de silencio (prototipo): de noche no se abre la pantalla completa
 * para recordatorios normales, pero la música y la voz SÍ suenan siempre en
 * la alarma principal (una medicina no puede quedar muda). Los importantes
 * abren pantalla completa incluso de noche.
 * El aviso previo solo notifica, nunca habla ni abre pantalla completa.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val description = intent.getStringExtra(EXTRA_DESCRIPTION).orEmpty()
        val phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER).orEmpty()
        val spokenText = intent.getStringExtra(EXTRA_SPOKEN_TEXT)
            ?.takeIf { it.isNotBlank() }
            ?: if (description.isBlank()) title else "$title. $description"
        val categoryKey = intent.getStringExtra(EXTRA_CATEGORY_KEY) ?: "other"
        val isImportant = intent.getBooleanExtra(EXTRA_IS_IMPORTANT, false)
        val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)
        val isPreAlert = intent.getBooleanExtra(EXTRA_IS_PRE_ALERT, false)
        val occurrenceAt = intent.getLongExtra(EXTRA_OCCURRENCE_AT, System.currentTimeMillis())

        when (intent.action) {
            ACTION_DONE -> {
                if (reminderId <= 0L) return
                ReminderSpeechService.stop(context)
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        ReminderManager(context).complete(reminderId)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_SNOOZE -> {
                if (reminderId <= 0L) return
                ReminderSpeechService.stop(context)
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        ReminderManager(context).snooze(reminderId)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_CALL_CONTACT -> {
                val number = intent.getStringExtra(EXTRA_PHONE_NUMBER).orEmpty()
                if (number.isBlank()) return
                // Se abre el marcador del sistema con el número listo. La persona
                // confirma allí la llamada; no pedimos permiso para llamar en silencio.
                val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                    data = android.net.Uri.parse("tel:${android.net.Uri.encode(number)}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(dialIntent) }
            }

            ACTION_TRIGGER -> {
                if (reminderId <= 0L) return
                val settings = SettingsRepository(context).loadOnce()
                val safeTitle = title.ifBlank {
                    context.getString(com.mirecordatorio.app.R.string.notification_fallback)
                }
                // El horario de silencio SOLO evita la pantalla completa:
                // la música y la voz suenan siempre en la alarma principal,
                // porque un medicamento no puede quedar mudo de noche.
                val inQuietHours = settings.isQuietNow() && !isImportant

                NotificationHelper.postReminder(
                    context = context,
                    reminderId = reminderId,
                    title = safeTitle,
                    description = description,
                    phoneNumber = phoneNumber,
                    categoryKey = categoryKey,
                    isImportant = isImportant,
                    isSnooze = isSnooze,
                    isPreAlert = isPreAlert,
                    occurrenceAtMillis = occurrenceAt,
                    allowFullScreen = settings.screenAlarm && !inQuietHours
                )

                // Voz + música: en la alarma principal (el aviso previo es silencioso).
                if (!isPreAlert) {
                    ReminderSpeechService.start(
                        context = context,
                        reminderId = reminderId,
                        message = spokenText.ifBlank { safeTitle }
                    )
                }
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER = "com.mirecordatorio.app.action.TRIGGER"
        const val ACTION_DONE = "com.mirecordatorio.app.action.DONE"
        const val ACTION_SNOOZE = "com.mirecordatorio.app.action.SNOOZE"
        const val ACTION_CALL_CONTACT = "com.mirecordatorio.app.action.CALL_CONTACT"

        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_DESCRIPTION = "extra_description"
        const val EXTRA_PHONE_NUMBER = "extra_phone_number"
        const val EXTRA_SPOKEN_TEXT = "extra_spoken_text"
        const val EXTRA_CATEGORY_KEY = "extra_category_key"
        const val EXTRA_IS_IMPORTANT = "extra_is_important"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_IS_PRE_ALERT = "extra_is_pre_alert"
        const val EXTRA_OCCURRENCE_AT = "extra_occurrence_at"

        // Compatibilidad con extras antiguos (la primera versión usaba estos nombres).
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_IS_URGENT = "extra_is_urgent"
    }
}
