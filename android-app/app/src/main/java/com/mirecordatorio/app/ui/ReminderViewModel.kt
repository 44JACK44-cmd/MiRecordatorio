package com.mirecordatorio.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mirecordatorio.app.data.AppSettings
import com.mirecordatorio.app.data.AssistantRepository
import com.mirecordatorio.app.data.AssistantState
import com.mirecordatorio.app.data.HistoryEntity
import com.mirecordatorio.app.data.Recurrence
import com.mirecordatorio.app.data.ReminderCategory
import com.mirecordatorio.app.data.ReminderEntity
import com.mirecordatorio.app.data.ReminderManager
import com.mirecordatorio.app.data.RecommendationRepository
import com.mirecordatorio.app.data.DailyRecommendation
import com.mirecordatorio.app.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/**
 * Puente entre Compose y [ReminderManager]/[SettingsRepository].
 * Al arrancar siembra los datos de ejemplo del prototipo (una sola vez).
 */
class ReminderViewModel(application: Application) : AndroidViewModel(application) {

    private val manager = ReminderManager(application)
    private val settingsRepository = SettingsRepository(application)
    private val assistantRepository = AssistantRepository(application)
    private val recommendationRepository = RecommendationRepository(application)

    val dailyRecommendation: StateFlow<DailyRecommendation> = recommendationRepository.current

    fun refreshRecommendation(force: Boolean = false) {
        viewModelScope.launch { recommendationRepository.refreshIfNeeded(force) }
    }

    /** XP, nivel, tareas y ejercicios del Asistente. */
    val assistantState: StateFlow<AssistantState> = assistantRepository.state.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = assistantRepository.load()
    )

    fun setAssistantTaskChecked(taskId: String, checked: Boolean) {
        assistantRepository.setTaskChecked(taskId, checked)
    }

    fun awardExercise(correct: Boolean) {
        assistantRepository.awardExercise(correct)
    }

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = settingsRepository.loadOnce()
    )

    val reminders: StateFlow<List<ReminderEntity>> = manager.reminders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    /** Todos, incluidos los pausados (filtro «Todos» de la lista). */
    val allReminders: StateFlow<List<ReminderEntity>> = manager.allReminders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val history: StateFlow<List<HistoryEntity>> = manager.history.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            if (!settingsRepository.loadOnce().seeded) {
                manager.seedDemo()
                settingsRepository.markSeeded()
            }
            recommendationRepository.refreshIfNeeded()
        }
    }

    fun canScheduleExactAlarms(): Boolean = manager.canScheduleExactAlarms()

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsRepository.update(transform)
    }

    fun markWelcomeSeen() = settingsRepository.markWelcomeSeen()

    /** Reprograma las alarmas futuras (p. ej. tras cambiar «avisar antes»). */
    fun rescheduleFuture() {
        viewModelScope.launch { manager.rescheduleAllFutureOnly() }
    }

    fun create(
        title: String,
        description: String,
        phoneNumber: String = "",
        category: ReminderCategory,
        date: LocalDate,
        time: LocalTime,
        recurrence: Recurrence,
        isImportant: Boolean,
        isEnabled: Boolean = true,
        onResult: (Result<ReminderEntity>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(
                manager.create(
                    title = title,
                    description = description,
                    phoneNumber = phoneNumber,
                    category = category,
                    date = date,
                    time = time,
                    recurrence = recurrence,
                    isImportant = isImportant,
                    isEnabled = isEnabled
                )
            )
        }
    }

    fun update(
        id: Long,
        title: String,
        description: String,
        phoneNumber: String = "",
        category: ReminderCategory,
        date: LocalDate,
        time: LocalTime,
        recurrence: Recurrence,
        isImportant: Boolean,
        isEnabled: Boolean,
        onResult: (Result<ReminderEntity>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(
                manager.update(
                    id = id,
                    title = title,
                    description = description,
                    phoneNumber = phoneNumber,
                    category = category,
                    date = date,
                    time = time,
                    recurrence = recurrence,
                    isImportant = isImportant,
                    isEnabled = isEnabled
                )
            )
        }
    }

    fun loadReminder(id: Long, onResult: (ReminderEntity?) -> Unit) {
        viewModelScope.launch { onResult(manager.getById(id)) }
    }

    fun complete(reminder: ReminderEntity) {
        viewModelScope.launch {
            manager.complete(reminder.id)
            // Cada recordatorio cumplido suma XP al Asistente (subir de nivel).
            assistantRepository.awardXp(AssistantRepository.XP_REMINDER_DONE)
        }
    }

    fun snooze(reminder: ReminderEntity) {
        viewModelScope.launch { manager.snooze(reminder.id) }
    }

    fun undo(entry: HistoryEntity) {
        viewModelScope.launch { manager.undoHistory(entry.id) }
    }

    fun setEnabled(reminder: ReminderEntity, enabled: Boolean) {
        viewModelScope.launch { manager.setEnabled(reminder.id, enabled) }
    }

    fun delete(reminder: ReminderEntity) {
        viewModelScope.launch { manager.delete(reminder) }
    }

    fun deleteAll(onDone: () -> Unit) {
        viewModelScope.launch {
            manager.deleteAll()
            settingsRepository.resetAll()
            settingsRepository.markSeeded()
            onDone()
        }
    }

    fun resetDemo(onDone: () -> Unit) {
        viewModelScope.launch {
            manager.deleteAll()
            manager.seedDemo()
            onDone()
        }
    }

    fun exportJson(onResult: (String) -> Unit) {
        viewModelScope.launch { onResult(manager.exportJson()) }
    }

    fun importJson(text: String, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching { manager.importJson(text) })
        }
    }
}
