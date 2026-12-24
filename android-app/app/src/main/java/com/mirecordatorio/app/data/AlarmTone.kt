package com.mirecordatorio.app.data

import com.mirecordatorio.app.R

/**
 * Tonos de alarma incluidos en el APK (seleccionables en Ajustes → Avisos).
 *
 * Fuentes Pixabay (licencia Pixabay, sin atribución obligatoria; se acreditan
 * por cortesía en el README):
 * - Campana de latón: "SFX - Ringing of a Large Brass Bell" (Fronbondi_Skegs)
 * - Alarma alegre: "funny Alarm" (3DAbrar)
 * - Tono de atención: "attention_tone_sm30" (freesound_community)
 * - Sirena fuerte: "Facility Siren (Loopable)" (freesound_community)
 * El tono «Campana suave» se generó en el proyecto (res/raw/recordatorio_tone.wav).
 */
enum class AlarmTone(
    val index: Int,
    val nombre: String,
    val descripcion: String
) {
    SUAVE(0, "Campana suave", "Campanadas tranquilas, ideal de noche."),
    CAMPANA_LATON(1, "Campana de latón", "Campana grande, clara y presente."),
    ALEGRE(2, "Alarma alegre", "Despertador amable, no asusta."),
    ATENCION(3, "Tono de atención", "Bip corto que se repite, tipo hospital."),
    SIRENA(4, "Sirena fuerte", "Sirena clásica, para quien duerme profundo.");

    val resId: Int
        get() = when (this) {
            SUAVE -> R.raw.recordatorio_tone
            CAMPANA_LATON -> R.raw.alarm_campana_latona
            ALEGRE -> R.raw.alarm_alegre
            ATENCION -> R.raw.alarm_atencion
            SIRENA -> R.raw.alarm_sirena
        }

    companion object {
        fun fromIndex(index: Int): AlarmTone =
            values().firstOrNull { it.index == index } ?: SUAVE
    }
}
