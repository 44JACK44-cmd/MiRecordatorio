package com.mirecordatorio.app.data

import android.content.Context
import com.mirecordatorio.app.alarm.AlarmScheduler
import com.mirecordatorio.app.alarm.NotificationHelper
import com.mirecordatorio.app.alarm.ReminderSpeechService
import com.mirecordatorio.app.core.ReminderTimeUtils
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Única puerta entre la UI/alarma y Room + [AlarmScheduler].
 * La usan las pantallas, la alarma a pantalla completa y los receptores,
 * para que "marcar hecho" signifique lo mismo desde cualquier sitio.
 */
class ReminderManager(context: Context) {

    private val appContext = context.applicationContext
    private val dao = ReminderDatabase.getInstance(appContext).reminderDao()
    private val settingsRepository = SettingsRepository(appContext)
    val scheduler = AlarmScheduler(appContext)

    val reminders: Flow<List<ReminderEntity>> = dao.observeEnabled()
    val allReminders: Flow<List<ReminderEntity>> = dao.observeAll()
    val history: Flow<List<HistoryEntity>> = dao.observeHistory()

    fun canScheduleExactAlarms(): Boolean = scheduler.canScheduleExactAlarms()

    suspend fun getById(id: Long): ReminderEntity? = dao.getById(id)

    suspend fun create(
        title: String,
        description: String,
        phoneNumber: String = "",
        category: ReminderCategory,
        date: LocalDate,
        time: LocalTime,
        recurrence: Recurrence,
        isImportant: Boolean,
        isEnabled: Boolean = true
    ): Result<ReminderEntity> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Escriba primero qué debe recordar."))
        }
        val triggerAt = firstTrigger(date = date, time = time, recurrence = recurrence)
        if (triggerAt <= System.currentTimeMillis()) {
            return Result.failure(
                IllegalArgumentException("Elija una fecha y hora que aún no hayan pasado.")
            )
        }
        val entity = ReminderEntity(
            title = cleanTitle,
            description = description.trim(),
            phoneNumber = phoneNumber.trim(),
            categoryKey = category.key,
            recurrenceKey = recurrence.key,
            nextTriggerAtMillis = triggerAt,
            isImportant = isImportant,
            isEnabled = isEnabled
        )
        val saved = entity.copy(id = dao.insert(entity))
        if (saved.isEnabled) scheduler.schedule(saved)
        return Result.success(saved)
    }

    suspend fun update(
        id: Long,
        title: String,
        description: String,
        phoneNumber: String = "",
        category: ReminderCategory,
        date: LocalDate,
        time: LocalTime,
        recurrence: Recurrence,
        isImportant: Boolean,
        isEnabled: Boolean
    ): Result<ReminderEntity> {
        val existing = dao.getById(id)
            ?: return Result.failure(IllegalArgumentException("Este recordatorio ya no existe."))
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Escriba primero qué debe recordar."))
        }
        val triggerAt = firstTrigger(date = date, time = time, recurrence = recurrence)
        if (triggerAt <= System.currentTimeMillis()) {
            return Result.failure(
                IllegalArgumentException("Elija una fecha y hora que aún no hayan pasado.")
            )
        }
        scheduler.cancel(existing)
        val updated = existing.copy(
            title = cleanTitle,
            description = description.trim(),
            phoneNumber = phoneNumber.trim(),
            categoryKey = category.key,
            recurrenceKey = recurrence.key,
            nextTriggerAtMillis = triggerAt,
            snoozedUntilMillis = null,
            isImportant = isImportant,
            isEnabled = isEnabled,
            completedAtMillis = null,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.update(updated)
        if (updated.isEnabled) scheduler.schedule(updated)
        NotificationHelper.cancel(appContext, id)
        return Result.success(updated)
    }

    /** "Ya lo hice": guarda historial y avanza la recurrencia (o apaga si es único). */
    suspend fun complete(id: Long) = actOnOccurrence(id, HistoryStatus.DONE)

    /** "No podré hacerlo": guarda como omitido y avanza igual que al completar. */
    suspend fun skip(id: Long) = actOnOccurrence(id, HistoryStatus.SKIPPED)

    /**
     * Pospone solo el aviso actual: guarda `snoozedUntil` aparte y programa una
     * alarma puntual. La hora de la pauta diaria no se toca.
     */
    suspend fun snooze(id: Long): Boolean {
        val reminder = dao.getById(id) ?: return false
        if (!reminder.isEnabled) return false
        val minutes = settingsRepository.loadOnce().snoozeMinutes.coerceAtLeast(1)
        val snoozedUntil = System.currentTimeMillis() + minutes * 60_000L
        val updated = reminder.copy(
            snoozedUntilMillis = snoozedUntil,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.update(updated)
        val ok = scheduler.scheduleSnooze(updated, minutes)
        NotificationHelper.cancel(appContext, id)
        ReminderSpeechService.stop(appContext)
        return ok
    }

    /** Deshace la última acción del Historial: la ocurrencia vuelve a pendiente. */
    suspend fun undoHistory(historyId: Long) {
        val entry = dao.getHistoryById(historyId) ?: return
        dao.deleteHistoryById(historyId)
        val reminder = dao.getById(entry.reminderId) ?: return
        val restored = reminder.copy(
            nextTriggerAtMillis = entry.occurrenceAtMillis,
            snoozedUntilMillis = null,
            isEnabled = true,
            completedAtMillis = null,
            updatedAtMillis = System.currentTimeMillis()
        )
        // Solo se reprograma si la hora es futura: si ya pasó, queda como
        // atrasado visible en la lista, sin disparar una alarma inmediata.
        scheduler.cancel(restored)
        dao.update(restored)
        if (restored.effectiveTriggerAtMillis > System.currentTimeMillis()) {
            scheduler.schedule(restored)
        }
        NotificationHelper.cancel(appContext, reminder.id)
    }

    /** Interruptor "Recordatorio activo" del prototipo (activar/pausar). */
    suspend fun setEnabled(id: Long, enabled: Boolean) {
        val reminder = dao.getById(id) ?: return
        val updated = reminder.copy(
            isEnabled = enabled,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.update(updated)
        if (enabled) {
            // Al reactivar solo se programa si la hora aún no pasó:
            // si está atrasado, queda visible en la lista sin alarma inmediata.
            if (updated.effectiveTriggerAtMillis > System.currentTimeMillis()) {
                scheduler.schedule(updated)
            }
        } else {
            scheduler.cancel(reminder)
            NotificationHelper.cancel(appContext, id)
            ReminderSpeechService.stop(appContext)
        }
    }

    suspend fun delete(reminder: ReminderEntity) {
        scheduler.cancel(reminder)
        NotificationHelper.cancel(appContext, reminder.id)
        dao.deleteHistoryForReminder(reminder.id)
        dao.deleteById(reminder.id)
    }

    /** Datos → Borrar todos mis datos: cancela todo y limpia ambas tablas. */
    suspend fun deleteAll() {
        for (reminder in dao.getAllOnce()) {
            scheduler.cancel(reminder)
            NotificationHelper.cancel(appContext, reminder.id)
        }
        dao.deleteAllHistory()
        dao.deleteAll()
    }

    /**
     * Tras reiniciar/actualizar/cambiar la hora: reprograma cada activo.
     * Si una hora quedó en el pasado mientras el teléfono estaba apagado,
     * se avisa enseguida (1 s) en vez de perder la toma en silencio; al
     * atenderla, la recurrencia salta al próximo futuro.
     */
    suspend fun rescheduleAllAfterBoot(): Int {
        val now = System.currentTimeMillis()
        var scheduled = 0
        for (reminder in dao.getEnabledOnce()) {
            val ok = if (reminder.effectiveTriggerAtMillis > now) {
                scheduler.schedule(reminder)
            } else {
                scheduler.scheduleAt(reminder, now + 1_000L, AlarmScheduler.Kind.MAIN)
            }
            if (ok) scheduled++
        }
        return scheduled
    }

    /** Solo futuros: se usa al cambiar ajustes (avisar antes, posponer, etc.). */
    suspend fun rescheduleAllFutureOnly() {
        val now = System.currentTimeMillis()
        for (reminder in dao.getEnabledOnce()) {
            if (reminder.effectiveTriggerAtMillis > now) {
                scheduler.schedule(reminder)
            }
        }
    }

    /** Datos de ejemplo idénticos a los del prototipo v4 (5 recordatorios). */
    suspend fun seedDemo() {
        if (dao.count() > 0) return
        val now = LocalDateTime.now()
        val today = now.toLocalDate()

        fun later(minutes: Long): LocalDateTime =
            now.plusMinutes(minutes).withSecond(0).withNano(0)

        val walk = later(35)
        val water = later(95)
        val food = later(215)
        val medTime = LocalTime.of(8, 0)
        val medDoneToday = now.hour >= 8

        suspend fun insert(
            title: String,
            description: String,
            category: ReminderCategory,
            dateTime: LocalDateTime,
            recurrence: Recurrence,
            important: Boolean
        ): ReminderEntity {
            val adjusted = if (recurrence == Recurrence.WEEKDAYS) {
                ReminderTimeUtils.adjustToWeekday(dateTime)
            } else {
                dateTime
            }
            val entity = ReminderEntity(
                title = title,
                description = description,
                categoryKey = category.key,
                recurrenceKey = recurrence.key,
                nextTriggerAtMillis = ReminderTimeUtils.toMillis(
                    adjusted.toLocalDate(), adjusted.toLocalTime()
                ),
                isImportant = important
            )
            val saved = entity.copy(id = dao.insert(entity))
            scheduler.schedule(saved)
            return saved
        }

        val medDate = if (medDoneToday) today.plusDays(1) else today
        val med = insert(
            "Tomar la pastilla de la presión",
            "1 tableta con un vaso de agua",
            ReminderCategory.MED,
            LocalDateTime.of(medDate, medTime),
            Recurrence.DAILY,
            important = true
        )
        if (medDoneToday) {
            dao.insertHistory(
                HistoryEntity(
                    reminderId = med.id,
                    title = med.title,
                    description = med.description,
                    categoryKey = med.categoryKey,
                    occurrenceAtMillis = ReminderTimeUtils.toMillis(today, medTime),
                    status = HistoryStatus.DONE.name,
                    actedAtMillis = System.currentTimeMillis() - 3 * 3_600_000L
                )
            )
        }
        insert("Tomar un vaso de agua", "", ReminderCategory.WATER, water, Recurrence.DAILY, false)
        insert("Almorzar", "Comida ligera y sin apuros", ReminderCategory.FOOD, food, Recurrence.DAILY, false)
        insert(
            "Cita con el doctor",
            "Llevar los resultados del laboratorio",
            ReminderCategory.APPT,
            LocalDateTime.of(today.plusDays(1), LocalTime.of(9, 0)),
            Recurrence.ONCE,
            important = true
        )
        insert(
            "Caminar 15 minutos",
            "En el parque o alrededor de casa",
            ReminderCategory.MOVE,
            walk,
            Recurrence.WEEKDAYS,
            important = false
        )
    }

    /** Datos → Descargar copia: JSON con todos los recordatorios (activos o no). */
    suspend fun exportJson(): String {
        val array = JSONArray()
        for (reminder in dao.getAllOnce()) {
            array.put(
                JSONObject().apply {
                    put("title", reminder.title)
                    put("description", reminder.description)
                    put("phoneNumber", reminder.phoneNumber)
                    put("category", reminder.categoryKey)
                    put("recurrence", reminder.recurrenceKey)
                    put("nextTriggerAtMillis", reminder.nextTriggerAtMillis)
                    put("important", reminder.isImportant)
                    put("enabled", reminder.isEnabled)
                }
            )
        }
        return JSONObject()
            .put("app", "mi-recordatorio")
            .put("version", 1)
            .put("reminders", array)
            .toString(2)
    }

    /**
     * Datos → Importar copia: crea los recordatorios del archivo.
     * Los que ya pasaron se recorren a la próxima ocurrencia futura.
     */
    suspend fun importJson(jsonText: String): Int {
        val root = JSONObject(jsonText)
        val array = root.optJSONArray("reminders") ?: return 0
        val now = System.currentTimeMillis()
        var imported = 0
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val title = item.optString("title").trim()
            if (title.isEmpty()) continue
            val recurrence = Recurrence.fromKey(item.optString("recurrence", "once"))
            var trigger = item.optLong("nextTriggerAtMillis", 0L)
            if (trigger <= 0L) continue
            trigger = if (trigger > now) {
                val ldt = ReminderTimeUtils.toLocalDateTime(trigger)
                val adjusted = if (recurrence == Recurrence.WEEKDAYS) {
                    ReminderTimeUtils.adjustToWeekday(ldt)
                } else {
                    ldt
                }
                ReminderTimeUtils.toMillis(adjusted.toLocalDate(), adjusted.toLocalTime())
            } else if (recurrence == Recurrence.ONCE) {
                val ldt = ReminderTimeUtils.toLocalDateTime(trigger).plusDays(1)
                ReminderTimeUtils.toMillis(ldt.toLocalDate(), ldt.toLocalTime())
            } else {
                ReminderTimeUtils.nextOccurrenceAfter(trigger, recurrence.key, now)
            }
            val entity = ReminderEntity(
                title = title,
                description = item.optString("description"),
                phoneNumber = item.optString("phoneNumber"),
                categoryKey = item.optString("category", "other"),
                recurrenceKey = recurrence.key,
                nextTriggerAtMillis = trigger,
                isImportant = item.optBoolean("important", false),
                isEnabled = item.optBoolean("enabled", true)
            )
            val saved = entity.copy(id = dao.insert(entity))
            if (saved.isEnabled) scheduler.schedule(saved)
            imported++
        }
        return imported
    }

    private suspend fun actOnOccurrence(id: Long, status: HistoryStatus) {
        val reminder = dao.getById(id) ?: return
        val now = System.currentTimeMillis()
        dao.insertHistory(
            HistoryEntity(
                reminderId = reminder.id,
                title = reminder.title,
                description = reminder.description,
                categoryKey = reminder.categoryKey,
                occurrenceAtMillis = reminder.nextTriggerAtMillis,
                status = status.name,
                actedAtMillis = now
            )
        )
        val updated = if (reminder.recurrence == Recurrence.ONCE) {
            reminder.copy(
                snoozedUntilMillis = null,
                isEnabled = false,
                completedAtMillis = now,
                updatedAtMillis = now
            )
        } else {
            reminder.copy(
                nextTriggerAtMillis = ReminderTimeUtils.nextOccurrenceAfter(
                    reminder.nextTriggerAtMillis, reminder.recurrence.key, now
                ),
                snoozedUntilMillis = null,
                completedAtMillis = now,
                updatedAtMillis = now
            )
        }
        dao.update(updated)
        scheduler.cancel(reminder)
        if (updated.isEnabled) scheduler.schedule(updated)
        NotificationHelper.cancel(appContext, id)
        ReminderSpeechService.stop(appContext)
    }

    private fun firstTrigger(date: LocalDate, time: LocalTime, recurrence: Recurrence): Long {
        val chosen = LocalDateTime.of(date, time)
        val adjusted = if (recurrence == Recurrence.WEEKDAYS) {
            ReminderTimeUtils.adjustToWeekday(chosen)
        } else {
            chosen
        }
        return ReminderTimeUtils.toMillis(adjusted.toLocalDate(), adjusted.toLocalTime())
    }
}
