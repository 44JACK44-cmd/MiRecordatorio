package com.mirecordatorio.app.data

import android.content.Context
import com.mirecordatorio.app.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalTime

/** Tamaño de letra de Ajustes → Pantalla (como `size` en el prototipo). */
enum class FontSizeOption(val factor: Float, val etiqueta: String) {
    NORMAL(1.0f, "Compacta"),
    GRANDE(1.12f, "Grande"),
    MUY_GRANDE(1.30f, "Muy grande");

    companion object {
        fun fromName(value: String?): FontSizeOption =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NORMAL
    }
}

/**
 * Ajustes del prototipo v4 persistidos en SharedPreferences:
 * avisos (pantalla/sonido/vibración), avisar antes, posponer por,
 * no molestar con horario, tamaño de letra y apariencia.
 */
data class AppSettings(
    val screenAlarm: Boolean = true,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val preAlertMinutes: Int = 0,
    val alarmToneIndex: Int = 0,
    val snoozeMinutes: Int = 10,
    val quietEnabled: Boolean = true,
    val quietFrom: String = "22:00",
    val quietTo: String = "07:00",
    val fontSize: FontSizeOption = FontSizeOption.NORMAL,
    val theme: AppThemeMode = AppThemeMode.CLARO,
    /** solid | lake | custom; the custom URI is persisted by the photo picker. */
    val backgroundChoice: String = "lake",
    val customBackgroundUri: String = "",
    val welcomeSeen: Boolean = false,
    val seeded: Boolean = false
) {
    /** ¿Estamos dentro del horario de silencio? Soporta ventana que cruza medianoche. */
    fun isQuietNow(now: LocalTime = LocalTime.now()): Boolean {
        if (!quietEnabled) return false
        val from = parseQuietTime(quietFrom) ?: return false
        val to = parseQuietTime(quietTo) ?: return false
        val crossesMidnight = from.isAfter(to)
        return if (crossesMidnight) {
            !now.isBefore(from) || now.isBefore(to)
        } else {
            !now.isBefore(from) && now.isBefore(to)
        }
    }

    companion object {
        fun parseQuietTime(value: String?): LocalTime? = try {
            if (value.isNullOrBlank()) null else LocalTime.parse(value.trim())
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Lee/escribe [AppSettings] y publica los cambios como [StateFlow] para que
 * Compose repinte (letra, tema, interruptores) sin reiniciar la app.
 * Los receptores de alarma la leen de forma síncrona con [loadOnce].
 */
class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadOnce())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun loadOnce(): AppSettings = AppSettings(
        screenAlarm = prefs.getBoolean(KEY_POP, true),
        sound = prefs.getBoolean(KEY_SOUND, true),
        vibration = prefs.getBoolean(KEY_VIB, true),
        preAlertMinutes = prefs.getInt(KEY_AHEAD, 0),
        alarmToneIndex = prefs.getInt(KEY_TONE, 0),
        snoozeMinutes = prefs.getInt(KEY_SNOOZE, 10),
        quietEnabled = prefs.getBoolean(KEY_QUIET, true),
        quietFrom = prefs.getString(KEY_QFROM, "22:00") ?: "22:00",
        quietTo = prefs.getString(KEY_QTO, "07:00") ?: "07:00",
        fontSize = FontSizeOption.fromName(prefs.getString(KEY_SIZE, null)),
        theme = AppThemeMode.fromName(prefs.getString(KEY_THEME, null)),
        backgroundChoice = prefs.getString(KEY_BACKGROUND_CHOICE, "lake") ?: "lake",
        customBackgroundUri = prefs.getString(KEY_BACKGROUND_URI, "") ?: "",
        welcomeSeen = prefs.getBoolean(KEY_ONBOARDED, false),
        seeded = prefs.getBoolean(KEY_SEEDED, false)
    )

    fun update(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        write(updated)
        _settings.value = updated
    }

    fun markWelcomeSeen() = update { it.copy(welcomeSeen = true) }

    fun markSeeded() = update { it.copy(seeded = true) }

    /** Borra ajustes y vuelve a los valores del prototipo (Datos → borrar todo). */
    fun resetAll() {
        val seeded = _settings.value.seeded
        prefs.edit().clear().apply()
        // Como el prototipo: borrar datos no vuelve a mostrar la bienvenida.
        val reset = AppSettings(seeded = seeded, welcomeSeen = true)
        write(reset)
        _settings.value = reset
    }

    private fun write(settings: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_POP, settings.screenAlarm)
            .putBoolean(KEY_SOUND, settings.sound)
            .putBoolean(KEY_VIB, settings.vibration)
            .putInt(KEY_AHEAD, settings.preAlertMinutes)
            .putInt(KEY_TONE, settings.alarmToneIndex)
            .putInt(KEY_SNOOZE, settings.snoozeMinutes)
            .putBoolean(KEY_QUIET, settings.quietEnabled)
            .putString(KEY_QFROM, settings.quietFrom)
            .putString(KEY_QTO, settings.quietTo)
            .putString(KEY_SIZE, settings.fontSize.name)
            .putString(KEY_THEME, settings.theme.name)
            .putString(KEY_BACKGROUND_CHOICE, settings.backgroundChoice)
            .putString(KEY_BACKGROUND_URI, settings.customBackgroundUri)
            .putBoolean(KEY_ONBOARDED, settings.welcomeSeen)
            .putBoolean(KEY_SEEDED, settings.seeded)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "mi_recordatorio_settings"
        private const val KEY_POP = "pop"
        private const val KEY_SOUND = "sound"
        private const val KEY_VIB = "vib"
        private const val KEY_AHEAD = "ahead"
        private const val KEY_TONE = "alarm_tone"
        private const val KEY_SNOOZE = "snooze"
        private const val KEY_QUIET = "quiet"
        private const val KEY_QFROM = "qFrom"
        private const val KEY_QTO = "qTo"
        private const val KEY_SIZE = "size"
        private const val KEY_THEME = "theme"
        private const val KEY_BACKGROUND_CHOICE = "background_choice"
        private const val KEY_BACKGROUND_URI = "background_uri"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_SEEDED = "seeded"
    }
}
