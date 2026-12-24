package com.mirecordatorio.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * Estado del Asistente: puntos de experiencia (XP), nivel, tareas diarias
 * y ejercicios mentales. Se guarda en SharedPreferences (local, sin cuenta).
 *
 * Reglas de puntos:
 * - Completar un recordatorio («Ya lo hice»): +10 XP.
 * - Marcar una tarea diaria por primera vez en el día: +15 XP.
 * - Acertar un ejercicio mental: +20 XP (participar: +5 XP).
 */
data class AssistantState(
    val xp: Int = 0,
    val tasksDoneTotal: Int = 0,
    val exercisesDone: Int = 0,
    val checkedTasksToday: Set<String> = emptySet(),
    val checkedDate: String = ""
) {
    val level: Int get() = AssistantLevels.levelFor(xp)
    val levelTitle: String get() = AssistantLevels.titleFor(level)
    val progressToNext: Float get() = AssistantLevels.progressFor(xp)
    val xpInLevel: Int get() = xp - (AssistantLevels.thresholdFor(level) ?: 0)
    val xpToNext: Int? get() = AssistantLevels.thresholdFor(level + 1)?.minus(xp)
    val nextThreshold: Int? get() = AssistantLevels.thresholdFor(level + 1)
}

/** Niveles por XP acumulado. Cada nivel se siente alcanzable en pocos días. */
object AssistantLevels {
    private val THRESHOLDS = listOf(0, 100, 250, 450, 700, 1000, 1400)
    private val TITLES = listOf(
        "Principiante",
        "Activo",
        "Explorador",
        "Constante",
        "Cuidadoso",
        "Experto",
        "Maestro del día a día"
    )

    fun levelFor(xp: Int): Int {
        var level = 1
        for ((index, threshold) in THRESHOLDS.withIndex()) {
            if (xp >= threshold) level = index + 1
        }
        return level.coerceAtMost(TITLES.size)
    }

    fun titleFor(level: Int): String = TITLES.getOrElse(level - 1) { TITLES.last() }

    fun thresholdFor(level: Int): Int? = THRESHOLDS.getOrNull(level - 1)

    fun progressFor(xp: Int): Float {
        val level = levelFor(xp)
        val current = thresholdFor(level) ?: 0
        val next = thresholdFor(level + 1) ?: return 1f
        if (next <= current) return 1f
        return ((xp - current).toFloat() / (next - current).toFloat()).coerceIn(0f, 1f)
    }
}

class AssistantRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AssistantState> = _state.asStateFlow()

    fun load(): AssistantState {
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString(KEY_DATE, "") ?: ""
        val checked = if (savedDate == today) {
            prefs.getStringSet(KEY_TASKS, emptySet()).orEmpty().toSet()
        } else {
            emptySet()
        }
        return AssistantState(
            xp = prefs.getInt(KEY_XP, 0),
            tasksDoneTotal = prefs.getInt(KEY_TASKS_TOTAL, 0),
            exercisesDone = prefs.getInt(KEY_EXERCISES, 0),
            checkedTasksToday = checked,
            checkedDate = today
        )
    }

    /** Marca/desmarca una tarea del día. Solo la primera marca del día suma XP. */
    fun setTaskChecked(taskId: String, checked: Boolean) {
        val current = _state.value
        val today = LocalDate.now().toString()
        val baseChecked = if (current.checkedDate == today) current.checkedTasksToday else emptySet()
        val isNewToday = checked && taskId !in baseChecked
        val updated = current.copy(
            checkedTasksToday = if (checked) baseChecked + taskId else baseChecked - taskId,
            checkedDate = today,
            xp = current.xp + if (isNewToday) XP_TASK else 0,
            tasksDoneTotal = current.tasksDoneTotal + if (isNewToday) 1 else 0
        )
        save(updated)
    }

    fun awardExercise(correct: Boolean) {
        val current = _state.value
        save(
            current.copy(
                xp = current.xp + if (correct) XP_EXERCISE_CORRECT else XP_EXERCISE_TRY,
                exercisesDone = current.exercisesDone + 1
            )
        )
    }

    fun awardXp(amount: Int) {
        if (amount <= 0) return
        save(_state.value.copy(xp = _state.value.xp + amount))
    }

    private fun save(state: AssistantState) {
        prefs.edit()
            .putInt(KEY_XP, state.xp)
            .putInt(KEY_TASKS_TOTAL, state.tasksDoneTotal)
            .putInt(KEY_EXERCISES, state.exercisesDone)
            .putStringSet(KEY_TASKS, state.checkedTasksToday)
            .putString(KEY_DATE, state.checkedDate)
            .apply()
        _state.value = state
    }

    companion object {
        const val XP_REMINDER_DONE = 10
        const val XP_TASK = 15
        const val XP_EXERCISE_CORRECT = 20
        const val XP_EXERCISE_TRY = 5

        private const val PREFS_NAME = "mi_recordatorio_assistant"
        private const val KEY_XP = "xp"
        private const val KEY_TASKS_TOTAL = "tasks_total"
        private const val KEY_EXERCISES = "exercises_done"
        private const val KEY_TASKS = "tasks_today"
        private const val KEY_DATE = "tasks_date"
    }
}
