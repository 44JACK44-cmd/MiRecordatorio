package com.mirecordatorio.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Recordatorio guardado en Room (modelo del prototipo v4).
 *
 * - [nextTriggerAtMillis] es la hora de la PRÓXIMA ocurrencia sin posponer.
 * - [snoozedUntilMillis] es aparte: posponer nunca sobrescribe la pauta.
 * - [isEnabled] es el interruptor "Recordatorio activo" del prototipo:
 *   apagado = pausado, no suena hasta reactivarlo.
 */
@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val title: String,
    val description: String = "",
    /** Número opcional para recordatorios Familia; solo se guarda localmente. */
    @ColumnInfo(defaultValue = "''")
    val phoneNumber: String = "",
    val categoryKey: String = ReminderCategory.OTHER.key,
    val recurrenceKey: String = Recurrence.ONCE.key,

    val nextTriggerAtMillis: Long,
    val snoozedUntilMillis: Long? = null,

    val isImportant: Boolean = false,
    val isEnabled: Boolean = true,

    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val category: ReminderCategory get() = ReminderCategory.fromKey(categoryKey)
    val recurrence: Recurrence get() = Recurrence.fromKey(recurrenceKey)

    /** Hora efectiva que manda ahora: si está pospuesto, manda el posponer. */
    val effectiveTriggerAtMillis: Long
        get() = snoozedUntilMillis ?: nextTriggerAtMillis

    /** Texto que se lee en voz alta: título y, si hay detalle, también el detalle. */
    fun spokenText(): String =
        if (description.isBlank()) title else "$title. $description"
}

/** Estado guardado de una ocurrencia ya atendida (Historial del prototipo). */
enum class HistoryStatus {
    DONE, SKIPPED
}

/**
 * Foto de una ocurrencia al hacerla/omitirla. Guarda título y categoría de ese
 * momento para que el Historial siga legible aunque luego se edite el recordatorio.
 */
@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val reminderId: Long,
    val title: String,
    val description: String = "",
    val categoryKey: String = ReminderCategory.OTHER.key,
    val occurrenceAtMillis: Long,
    val status: String = HistoryStatus.DONE.name,
    val actedAtMillis: Long = System.currentTimeMillis()
) {
    val category: ReminderCategory get() = ReminderCategory.fromKey(categoryKey)
    val historyStatus: HistoryStatus
        get() = if (status == HistoryStatus.SKIPPED.name) HistoryStatus.SKIPPED else HistoryStatus.DONE
}
