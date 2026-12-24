package com.mirecordatorio.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Cálculos de fecha/hora puros (sin Android), fáciles de probar.
 *
 * Se usa java.time para que "todos los días a las 08:00" se calcule en hora
 * local real y no sumando 24 h a ciegas (así no se rompe ante cambios de
 * horario de verano en otros países; en Perú no aplica, pero el código
 * queda correcto igual).
 */
object ReminderTimeUtils {

    private val localePeru = Locale("es", "PE")

    private val dateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'a las' h:mm a", localePeru)

    private val timeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", localePeru)

    fun toMillis(
        date: LocalDate,
        time: LocalTime,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long = LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()

    fun toLocalDateTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDateTime()

    /**
     * Siguiente ocurrencia diaria estrictamente posterior a [nowMillis].
     * Si la hora de hoy ya pasó (p. ej. el teléfono estuvo apagado),
     * salta al día siguiente y nunca devuelve un instante pasado: eso
     * evita bucles de alarmas inmediatas tras reiniciar.
     */
    fun nextDailyTriggerAfter(
        currentTriggerMillis: Long,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDateTime()
        var candidate = toLocalDateTime(currentTriggerMillis, zone)
        if (!candidate.isAfter(now)) {
            candidate = candidate.plusDays(1)
        }
        while (!candidate.isAfter(now)) {
            candidate = candidate.plusDays(1)
        }
        return candidate.atZone(zone).toInstant().toEpochMilli()
    }

    fun formatDateTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val text = dateTimeFormatter.format(toLocalDateTime(epochMillis, zone))
        return text.replaceFirstChar { it.titlecase(localePeru) }
    }

    fun formatTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        timeFormatter.format(toLocalDateTime(epochMillis, zone))

    /** "Hoy", "Mañana" o "Miércoles 10 de diciembre", como en el prototipo. */
    fun formatHumanDate(
        epochMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val date = toLocalDateTime(epochMillis, zone).toLocalDate()
        val today = toLocalDateTime(nowMillis, zone).toLocalDate()
        return when (date) {
            today -> "Hoy"
            today.plusDays(1) -> "Mañana"
            today.minusDays(1) -> "Ayer"
            else -> DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", localePeru)
                .format(date)
                .replaceFirstChar { it.titlecase(localePeru) }
        }
    }

    fun isSameDay(
        firstMillis: Long,
        secondMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Boolean =
        toLocalDateTime(firstMillis, zone).toLocalDate() ==
            toLocalDateTime(secondMillis, zone).toLocalDate()

    /** Si cae sábado/domingo, lo mueve al lunes siguiente a la misma hora. */
    fun adjustToWeekday(dateTime: LocalDateTime): LocalDateTime {
        var result = dateTime
        while (result.dayOfWeek == java.time.DayOfWeek.SATURDAY ||
            result.dayOfWeek == java.time.DayOfWeek.SUNDAY
        ) {
            result = result.plusDays(1)
        }
        return result
    }

    /**
     * Siguiente ocurrencia según la recurrencia (paso 5 del prototipo),
     * estrictamente posterior a [nowMillis]. Para ONCE devuelve el mismo
     * instante: quien llama decide desactivarlo al completarse.
     *
     * Nunca devuelve el pasado: así, tras días apagado, la cadena diaria
     * se repara sola al próximo futuro en vez de entrar en bucle.
     */
    fun nextOccurrenceAfter(
        triggerMillis: Long,
        recurrenceKey: String,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val now = toLocalDateTime(nowMillis, zone)
        var candidate = toLocalDateTime(triggerMillis, zone)
        if (recurrenceKey == "weekdays") {
            candidate = adjustToWeekday(candidate)
        }
        if (recurrenceKey == "once") return triggerMillis

        while (!candidate.isAfter(now)) {
            candidate = when (recurrenceKey) {
                "weekly" -> candidate.plusWeeks(1)
                else -> candidate.plusDays(1)
            }
            if (recurrenceKey == "weekdays") {
                candidate = adjustToWeekday(candidate)
            }
        }
        return candidate.atZone(zone).toInstant().toEpochMilli()
    }

    /** ¿La hora [time] de [date] ya pasó respecto de [nowMillis]? */
    fun isPast(
        date: LocalDate,
        time: LocalTime,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Boolean = toMillis(date, time, zone) <= nowMillis
}
