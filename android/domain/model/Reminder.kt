package com.mirecordatorio.domain.model

import java.time.LocalDateTime

/**
 * Representa un recordatorio en el dominio de la aplicación.
 * Este modelo es agnóstico a la base de datos y a la API.
 */
data class Reminder(
    val id: Long = 0L, // 0 indica que aún no está persistido
    
    // --- Información Básica ---
    val title: String,           // Ej: "Tomar pastilla azul"
    val description: String = "", // Detalles adicionales (dosis, con comida, etc.)
    
    // --- Clasificación y Prioridad ---
    val category: Category,      // SALUD, HOGAR, TRABAJO, ESTUDIO, PERSONAL, FAMILIA, EVENTOS
    val priority: Priority,      // NORMAL, IMPORTANTE, URGENTE (Crítico para Modo Fácil)
    
    // --- Temporalidad ---
    val scheduledAt: LocalDateTime, // Fecha y hora exacta programada
    val recurrenceRule: String? = null, // Regla iCal RRULE (ej: "FREQ=DAILY;INTERVAL=2")
    val isCompleted: Boolean = false,
    val completedAt: LocalDateTime? = null,
    
    // --- Accesibilidad y UX ---
    val isCritical: Boolean = false, // Si es true, usa AlarmManager exacto + sonido persistente
    val voiceLabel: String? = null,  // Texto optimizado para TalkBack/VoiceOver
    val iconResId: Int? = null,      // Referencia a recurso drawable para UI visual
    
    // --- Metadatos ---
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val syncStatus: SyncStatus = SyncStatus.PENDING // LOCAL_ONLY, SYNCED, CONFLICT
)

enum class Category(val displayName: String, val defaultIcon: Int) {
    SALUD("Salud", R.drawable.ic_health),
    HOGAR("Hogar", R.drawable.ic_home),
    TRABAJO("Trabajo", R.drawable.ic_work),
    ESTUDIO("Estudio", R.drawable.ic_study),
    PERSONAL("Personal", R.drawable.ic_personal),
    FAMILIA("Familia", R.drawable.ic_family),
    EVENTOS("Eventos", R.drawable.ic_event);
    
    companion object {
        fun fromString(value: String): Category = 
            values().find { it.name == value.uppercase() } ?: PERSONAL
    }
}

enum class Priority(val level: Int, val colorRes: Int) {
    NORMAL(1, R.color.priority_normal),
    IMPORTANTE(2, R.color.priority_important),
    URGENTE(3, R.color.priority_urgent);
    
    companion object {
        fun fromLevel(level: Int): Priority = 
            values().find { it.level == level } ?: NORMAL
    }
}

enum class SyncStatus {
    LOCAL_ONLY, SYNCED, PENDING, CONFLICT
}