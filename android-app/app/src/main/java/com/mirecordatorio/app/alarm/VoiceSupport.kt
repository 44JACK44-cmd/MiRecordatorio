package com.mirecordatorio.app.alarm

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

/**
 * Selección robusta de voz en español para TextToSpeech.
 *
 * Problema frecuente: pedir solo `es-PE` en un teléfono sin datos de voz en
 * español devuelve LANG_MISSING_DATA y la alarma queda muda (solo llega la
 * notificación). Aquí se prueba una cadena de idiomas y se usa la primera
 * que el motor tenga instalada; se registra en logcat para diagnosticar.
 */
object VoiceSupport {

    private const val TAG = "VoiceSupport"

    private val CANDIDATES: List<Locale> = listOf(
        Locale("es", "PE"),
        Locale("es", "ES"),
        Locale("es", "MX"),
        Locale("es", "US"),
        Locale("es"),
        Locale.getDefault(),
        Locale.ENGLISH,
        Locale("en", "US")
    )

    /**
     * Elige y fija el mejor idioma disponible (>= 0: disponible o disponible
     * con país distinto). Devuelve el idioma fijado. Si ninguno está
     * disponible, fija el del sistema como último intento y lo registra.
     */
    fun selectVoice(tts: TextToSpeech): Locale {
        for (locale in CANDIDATES) {
            val availability = tts.isLanguageAvailable(locale)
            Log.i(TAG, "isLanguageAvailable($locale) = $availability")
            if (availability >= 0) {
                val result = tts.setLanguage(locale)
                Log.i(TAG, "setLanguage($locale) = $result")
                if (result >= 0) return locale
            }
        }
        val fallback = Locale.getDefault()
        val result = tts.setLanguage(fallback)
        Log.w(TAG, "Sin voz en español instalada; último intento con $fallback = $result")
        return fallback
    }

    /**
     * Prueba rápida de voz desde Ajustes: crea un motor temporal, elige el
     * mejor español disponible y lee una frase de prueba.
     * [onResult] recibe (seEscuchóBien, detalle) y siempre libera el motor.
     */
    fun speakTest(context: Context, onResult: (Boolean, String) -> Unit) {
        var finished = false
        var engine: TextToSpeech? = null

        fun finish(ok: Boolean, detail: String) {
            if (finished) return
            finished = true
            runCatching { engine?.stop() }
            runCatching { engine?.shutdown() }
            onResult(ok, detail)
        }

        engine = TextToSpeech(context) { status ->
            val tts = engine ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) {
                finish(false, "este teléfono no tiene un motor de voz en español")
                return@TextToSpeech
            }
            val locale = selectVoice(tts)
            tts.setSpeechRate(0.85f)
            tts.setPitch(1.0f)
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    finish(true, locale.displayLanguage)
                }

                @Suppress("DEPRECATION")
                override fun onError(utteranceId: String?) {
                    finish(false, "la voz en español no está instalada")
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    finish(false, "la voz en español no está instalada")
                }
            })
            val started = tts.speak(
                "Prueba de voz. Recuerde tomar su pastilla con un vaso de agua.",
                TextToSpeech.QUEUE_FLUSH,
                null,
                "voice-test"
            )
            if (started == TextToSpeech.ERROR) {
                finish(false, "la voz en español no está instalada")
            }
        }
    }
}
