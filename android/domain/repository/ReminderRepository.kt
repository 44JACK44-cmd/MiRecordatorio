package com.mirecordatorio.domain.repository

import com.mirecordatorio.domain.model.Reminder
import kotlinx.coroutines.flow.Flow

/**
 * Contrato abstracto para el acceso a datos de recordatorios.
 * La implementación concreta puede ser Local (Room), Remote (API) o Híbrida.
 */
interface ReminderRepository {

    /**
     * Obtiene los recordatorios programados para HOY.
     * Retorna un Flow para reaccionar automáticamente a cambios en BD.
     */
    fun getTodaysReminders(): Flow<List<Reminder>>

    /**
     * Obtiene todos los recordatorios críticos pendientes (no completados).
     * Usado por el sistema de alarmas y notificaciones persistentes.
     */
    suspend fun getPendingCriticalReminders(): List<Reminder>

    /**
     * Agrega un nuevo recordatorio al sistema.
     * @return Result con el ID generado o error de validación.
     */
    suspend fun addReminder(reminder: Reminder): Result<Long>

    /**
     * Marca un recordatorio como completado.
     * Actualiza automáticamente completedAt y syncStatus.
     */
    suspend fun markAsCompleted(id: Long): Result<Unit>

    /**
     * Omite un recordatorio (ej: medicamento tomado fuera de horario).
     * Permite registrar motivo para análisis futuro.
     */
    suspend fun skipReminder(id: Long, reason: String? = null): Result<Unit>

    /**
     * Elimina permanentemente un recordatorio.
     * Solo permitido si no es crítico o está completado.
     */
    suspend fun deleteReminder(id: Long): Result<Unit>

    /**
     * Sincroniza cambios locales con el servidor.
     * Implementa lógica offline-first y resolución de conflictos.
     */
    suspend fun syncWithServer(): Result<Unit>
}