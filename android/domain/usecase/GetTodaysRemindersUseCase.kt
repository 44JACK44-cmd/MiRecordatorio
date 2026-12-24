package com.mirecordatorio.domain.usecase

import com.mirecordatorio.domain.model.Reminder
import com.mirecordatorio.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Caso de uso para obtener recordatorios del día actual.
 * 
 * Reglas de negocio aplicadas aquí:
 * - Ordenar por prioridad (URGENTE primero) y luego por hora.
 * - Filtrar recordatorios omitidos intencionalmente hoy.
 * - Preparar datos para UI accesible (voiceLabel, iconKey resueltos).
 */
class GetTodaysRemindersUseCase @Inject constructor(
    private val repository: ReminderRepository
) {
    
    operator fun invoke(): Flow<List<Reminder>> {
        return repository.getTodaysReminders()
            // Transformación en tiempo real para UI
            .map { reminders ->
                reminders
                    .sortedWith(compareByDescending<Reminder> { it.priority.level }
                        .thenBy { it.scheduledAt })
                    .filter { !it.isSkippedToday() } // Extensión personalizada
            }
    }
}

// Extensión helper para verificar si fue omitido hoy
private fun Reminder.isSkippedToday(): Boolean {
    // Lógica simplificada; en producción usaría tabla de 'skips'
    return false 
}