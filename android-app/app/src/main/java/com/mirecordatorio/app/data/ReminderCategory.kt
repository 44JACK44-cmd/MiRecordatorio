package com.mirecordatorio.app.data

import androidx.compose.ui.graphics.Color
import com.mirecordatorio.app.R

/** Categorías del prototipo v4, con colores tierra apagados y premium. */
enum class ReminderCategory(
    val key: String,
    val nombre: String,
    val iconRes: Int,
    val bg: Color,
    val ink: Color,
    /** Consejo breve, general y no sustitutivo de indicación profesional. */
    val recommendation: String
) {
    MED("med", "Medicina", R.drawable.ic_pill, Color(0xFFF7E3D3), Color(0xFF8A3B12), "Siga la dosis y el horario indicados por su profesional de salud."),
    WATER("water", "Agua", R.drawable.ic_drop, Color(0xFFDCE9F3), Color(0xFF1F4E6E), "Tenga agua cerca. Siga la cantidad recomendada para usted."),
    FOOD("food", "Comida", R.drawable.ic_food, Color(0xFFF5E7C3), Color(0xFF6E4E0A), "Idea general: combine verduras, fruta y proteína. Siga su dieta indicada por un profesional."),
    MOVE("move", "Movimiento", R.drawable.ic_walk, Color(0xFFE4EBD3), Color(0xFF40591A), "Muévase a su ritmo y deténgase si siente molestia."),
    FAMILY("family", "Familia", R.drawable.ic_phone, Color(0xFFF0E1D1), Color(0xFF6E4520), "Una llamada puede acercarle a quien quiere."),
    APPT("appt", "Cita", R.drawable.ic_calendar, Color(0xFFE3E7EE), Color(0xFF2F4257), "Prepare sus preguntas y lleve los documentos necesarios."),
    OTHER("other", "Otro", R.drawable.ic_bell, Color(0xFFECE8DF), Color(0xFF55534E), "Haga una cosa a la vez. Puede marcarla al terminar.");

    companion object {
        fun fromKey(key: String?): ReminderCategory =
            values().firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OTHER
    }
}

/** Recurrencia del prototipo v4 (paso 5 del formulario). */
enum class Recurrence(val key: String, val etiqueta: String, val shortLabel: String) {
    ONCE("once", "Una vez", "Una vez"),
    DAILY("daily", "Todos los días", "Diario"),
    WEEKDAYS("weekdays", "Lunes a viernes", "Lun–Vie"),
    WEEKLY("weekly", "Cada semana", "Semanal");

    companion object {
        fun fromKey(key: String?): Recurrence =
            values().firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ONCE
    }
}
