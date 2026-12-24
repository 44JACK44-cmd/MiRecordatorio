package com.mirecordatorio.app.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import com.mirecordatorio.app.R
import com.mirecordatorio.app.data.SettingsRepository
import java.util.Locale

/**
 * Anuncia el recordatorio EN BUCLE hasta que la persona lo atiende:
 *
 * 1. **Música de fondo**: un tono de campana suave (`res/raw/recordatorio_tone.wav`)
 *    suena en repeat continuo por el canal de alarma, para que se oiga aunque
 *    el teléfono esté en silencio o bloqueado. Respeta el ajuste «Sonido».
 * 2. **Voz encima**: TextToSpeech en español (Perú) a velocidad pausada 0.85,
 *    leyendo el título y el detalle **dos veces** seguidas.
 * 3. La música **no para sola** a la primera frase: sigue sonando hasta que
 *    la persona toca «Ya lo hice», «Posponer» u «Omitir» (esos botones detienen
 *    el servicio), con un tope de seguridad de 3 minutos.
 *
 * Vive en un servicio en primer plano porque un BroadcastReceiver muere al
 * devolver onReceive(): sin esto, con la pantalla bloqueada el proceso caería
 * antes de terminar de sonar.
 */
class ReminderSpeechService : Service(), TextToSpeech.OnInitListener {

    private var textToSpeech: TextToSpeech? = null
    private var musicPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var currentMessage: String = ""
    private var currentReminderId: Long = -1L
    private var initialized = false
    private var speakAttempt = 0

    private val mainHandler = Handler(Looper.getMainLooper())
    private var finished = false

    private val voiceTimeout = Runnable { stopVoice() }
    private val musicTimeout = Runnable { stopAll() }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "com.mirecordatorio.app:ReminderSpeech"
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        currentReminderId = intent?.getLongExtra(EXTRA_REMINDER_ID, -1L) ?: -1L
        currentMessage = intent?.getStringExtra(EXTRA_MESSAGE)
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.notification_fallback)
        finished = false
        speakAttempt = 0

        // Debe llamarse enseguida tras startForegroundService (Android 12+).
        val notification = NotificationHelper.buildForegroundNotification(this, currentReminderId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                foregroundNotificationId(currentReminderId),
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(foregroundNotificationId(currentReminderId), notification)
        }

        // La CPU no debe dormirse mientras suena (pantalla bloqueada).
        if (wakeLock?.isHeld != true) {
            wakeLock?.acquire(ALARM_TOTAL_TIME_MS)
        }

        // Tope de seguridad: si nadie atiende, la música para a los 3 minutos
        // (la notificación queda en la bandeja para atenderla después).
        mainHandler.removeCallbacks(musicTimeout)
        mainHandler.postDelayed(musicTimeout, ALARM_TOTAL_TIME_MS)

        // Música de fondo en bucle (si el ajuste «Sonido» está activado).
        val settings = SettingsRepository(this).loadOnce()
        if (settings.sound) {
            startMusic()
        }

        if (textToSpeech == null) {
            textToSpeech = TextToSpeech(this, this)
        } else if (initialized) {
            speakNow()
        }
        return START_NOT_STICKY
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            // Sin motor de voz sigue la música: el aviso no se pierde.
            initialized = false
            return
        }
        initialized = true
        speakNow()
    }

    private fun startMusic() {
        if (musicPlayer != null) return
        try {
            // OJO con el orden: los AudioAttributes se fijan ANTES de prepare().
            // (Con MediaPlayer.create() ya viene preparado y fijarlos después
            // puede lanzar IllegalStateException y dejar la alarma muda.)
            val tone = com.mirecordatorio.app.data.AlarmTone.fromIndex(
                SettingsRepository(this).loadOnce().alarmToneIndex
            )
            val player = MediaPlayer()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            resources.openRawResourceFd(tone.resId).use { fd ->
                player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            }
            player.isLooping = true
            player.setVolume(0.7f, 0.7f)
            player.prepare()
            player.start()
            musicPlayer = player
            android.util.Log.i("ReminderSpeech", "Música de alarma iniciada: ${tone.nombre}")
        } catch (error: Exception) {
            android.util.Log.e("ReminderSpeech", "No se pudo iniciar la música de alarma", error)
            musicPlayer = null
        }
    }

    private fun speakNow() {
        val tts = textToSpeech ?: return
        speakAttempt++

        // Español de Perú primero; si el teléfono no trae esa voz instalada,
        // se recorre la cadena de idiomas (es-ES, es-MX, es genérico, sistema)
        // en vez de quedarse mudo. Ver VoiceSupport.selectVoice.
        VoiceSupport.selectVoice(tts)

        // Ritmo pausado pensado para adultos mayores.
        tts.setSpeechRate(0.85f)
        tts.setPitch(1.0f)
        // Canal de alarma: se escucha aunque el tono de notificaciones esté bajo.
        tts.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                mainHandler.post { onUtteranceFinished() }
            }

            @Suppress("DEPRECATION")
            override fun onError(utteranceId: String?) {
                mainHandler.post { onUtteranceFinished() }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post { onUtteranceFinished() }
            }
        })

        mainHandler.removeCallbacks(voiceTimeout)
        mainHandler.postDelayed(voiceTimeout, VOICE_TIMEOUT_MS)

        val utteranceId = "reminder-$currentReminderId-$speakAttempt-${System.currentTimeMillis()}"
        val result = tts.speak(currentMessage, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.ERROR) {
            onUtteranceFinished()
        }
    }

    /** La voz se repite una segunda vez; la música sigue sonando hasta atender. */
    private fun onUtteranceFinished() {
        if (finished) return
        if (speakAttempt < MAX_VOICE_REPEATS && textToSpeech != null) {
            speakNow()
        } else {
            stopVoice()
        }
    }

    /** Para solo la voz (la música de fondo continúa). */
    private fun stopVoice() {
        mainHandler.removeCallbacks(voiceTimeout)
        try {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        } catch (_: Exception) {
            // Ya se está cerrando la voz; nada más que liberar.
        }
        textToSpeech = null
        initialized = false
    }

    /** Para todo: voz, música en bucle y servicio. Lo llaman los botones de atender. */
    private fun stopAll() {
        if (finished) return
        finished = true
        mainHandler.removeCallbacks(voiceTimeout)
        mainHandler.removeCallbacks(musicTimeout)
        stopVoice()
        try {
            musicPlayer?.stop()
            musicPlayer?.release()
        } catch (_: Exception) {
            // El reproductor ya estaba detenido.
        }
        musicPlayer = null
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (!finished) stopAll()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun foregroundNotificationId(reminderId: Long): Int =
        (reminderId + 1_000_000L).toInt().coerceAtLeast(1)

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_MESSAGE = "extra_message"

        /** La voz se lee dos veces; la música de fondo suena hasta atender (tope 3 min). */
        private const val MAX_VOICE_REPEATS = 2
        private const val VOICE_TIMEOUT_MS = 25_000L
        private const val ALARM_TOTAL_TIME_MS = 180_000L

        /**
         * Las alarmas exactas están exentas de la restricción de arrancar
         * servicios en segundo plano, pero se captura cualquier rechazo del
         * fabricante para no tumbar el receptor: la notificación ya sonó.
         */
        fun start(context: Context, reminderId: Long, message: String) {
            val intent = Intent(context, ReminderSpeechService::class.java).apply {
                putExtra(EXTRA_REMINDER_ID, reminderId)
                putExtra(EXTRA_MESSAGE, message)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (error: Exception) {
                // La notificación queda publicada, pero registramos el fallo:
                // en Ajustes hay botones de prueba de sonido y de voz para
                // distinguir "no arrancó el servicio" de "sin voz en español".
                android.util.Log.e("ReminderSpeech", "No se pudo iniciar el servicio de alarma", error)
            }
        }

        /** Detiene música y voz al atender la alarma (seguro si no está sonando). */
        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, ReminderSpeechService::class.java))
            }
        }
    }
}
