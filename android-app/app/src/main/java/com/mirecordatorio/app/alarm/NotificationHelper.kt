package com.mirecordatorio.app.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mirecordatorio.app.MainActivity
import com.mirecordatorio.app.R

/**
 * Canal y notificaciones de recordatorio (alta prioridad, como el prototipo).
 *
 * La notificación lleva el título, el detalle en texto grande y dos botones:
 * «Ya lo hice» y «Posponer». Además, si el ajuste «Aviso en pantalla» está
 * activado, trae `fullScreenIntent` hacia [AlarmActivity]: la pantalla grande
 * de alarma del prototipo, incluso con el teléfono bloqueado.
 */
object NotificationHelper {

    const val CHANNEL_ID = "recordatorios_alta"

    fun ensureChannel(context: Context) = applyChannelSettings(context, sound = true, vibration = true)

    /**
     * (Re)crea el canal con sonido/vibración según Ajustes. En Android los
     * canales son inmutables tras crearlos, así que cambiar el interruptor
     * recrea el canal: el siguiente aviso ya respeta el nuevo ajuste.
     */
    fun applyChannelSettings(context: Context, sound: Boolean, vibration: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            manager.getNotificationChannel(CHANNEL_ID)?.let { existing ->
                val sameSound = (existing.sound != null) == sound
                val sameVibration = existing.vibrationPattern != null || !vibration
                if (sameSound && sameVibration) return
                manager.deleteNotificationChannel(CHANNEL_ID)
            }
        }

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_reminders_description)
            enableVibration(vibration)
            vibrationPattern = longArrayOf(0, 400, 250, 400)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            if (sound) {
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            } else {
                setSound(null, null)
            }
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Publica el aviso que el adulto mayor puede atender sin desbloquear.
     * [allowFullScreen] suma la pantalla completa de alarma (prototipo).
     */
    fun postReminder(
        context: Context,
        reminderId: Long,
        title: String,
        description: String,
        phoneNumber: String,
        categoryKey: String,
        isImportant: Boolean,
        isSnooze: Boolean,
        isPreAlert: Boolean,
        occurrenceAtMillis: Long,
        allowFullScreen: Boolean = true
    ) {
        ensureChannel(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(
                when {
                    isPreAlert -> context.getString(R.string.notification_title_pre_alert)
                    isImportant -> context.getString(R.string.notification_title_urgent)
                    else -> context.getString(R.string.notification_title)
                }
            )
            .setContentText(if (description.isBlank()) title else "$title · $description")
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayText(title, description)))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(false)
            .setOngoing(false)
            .setColor(0xFF1E3A5F.toInt())
            .setContentIntent(mainActivityIntent(context, reminderId))
            .addAction(
                R.drawable.ic_check,
                context.getString(R.string.notification_done),
                actionIntent(context, reminderId, title, description, phoneNumber, categoryKey, isImportant, AlarmReceiver.ACTION_DONE, 5)
            )
            .addAction(
                R.drawable.ic_clock,
                context.getString(R.string.notification_snooze),
                actionIntent(context, reminderId, title, description, phoneNumber, categoryKey, isImportant, AlarmReceiver.ACTION_SNOOZE, 6)
            )

        // Un recordatorio de llamada puede incluir acceso directo desde el aviso.
        if (categoryKey == "family" && phoneNumber.isNotBlank() && !isPreAlert) {
            builder.addAction(
                R.drawable.ic_phone,
                "Llamar",
                callIntent(context, reminderId, phoneNumber)
            )
        }

        if (allowFullScreen && !isPreAlert) {
            val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                AlarmActivity.fillExtras(
                    intent = this,
                    reminderId = reminderId,
                    title = title,
                    description = description,
                    phoneNumber = phoneNumber,
                    categoryKey = categoryKey,
                    isImportant = isImportant,
                    occurrenceAtMillis = occurrenceAtMillis,
                    isTest = false
                )
            }
            val pending = PendingIntent.getActivity(
                context,
                (reminderId * 10 + 9).toInt(),
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setFullScreenIntent(pending, true)
        }

        try {
            NotificationManagerCompat.from(context).notify(
                reminderId.toInt(),
                builder.build()
            )
        } catch (security: SecurityException) {
            // Android 13+ sin POST_NOTIFICATIONS: la voz sigue sonando porque
            // depende del servicio, no de este permiso. La UI lo advierte.
        }
    }

    /**
     * Notificación propia del servicio de voz. Usa un ID distinto al del aviso
     * principal para que, al terminar de hablar, no desaparezca la notificación
     * que el usuario todavía debe atender.
     */
    fun buildForegroundNotification(context: Context, reminderId: Long): android.app.Notification {
        ensureChannel(context)
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.notification_speaking))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(mainActivityIntent(context, reminderId))
            .setColor(0xFF1E3A5F.toInt())
            .build()
    }

    fun cancel(context: Context, reminderId: Long) {
        NotificationManagerCompat.from(context).cancel(reminderId.toInt())
    }

    private fun displayText(title: String, description: String): String =
        if (description.isBlank()) title else "$title. $description"

    private fun mainActivityIntent(context: Context, reminderId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        return PendingIntent.getActivity(
            context,
            (reminderId * 10 + 7).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun callIntent(context: Context, reminderId: Long, phoneNumber: String): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_CALL_CONTACT
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(AlarmReceiver.EXTRA_PHONE_NUMBER, phoneNumber)
        }
        return PendingIntent.getBroadcast(
            context,
            (reminderId * 10 + 4).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionIntent(
        context: Context,
        reminderId: Long,
        title: String,
        description: String,
        phoneNumber: String,
        categoryKey: String,
        isImportant: Boolean,
        action: String,
        requestCodeOffset: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(AlarmReceiver.EXTRA_TITLE, title)
            putExtra(AlarmReceiver.EXTRA_DESCRIPTION, description)
            putExtra(AlarmReceiver.EXTRA_PHONE_NUMBER, phoneNumber)
            putExtra(AlarmReceiver.EXTRA_CATEGORY_KEY, categoryKey)
            putExtra(AlarmReceiver.EXTRA_IS_IMPORTANT, isImportant)
        }
        return PendingIntent.getBroadcast(
            context,
            (reminderId * 10 + requestCodeOffset).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
