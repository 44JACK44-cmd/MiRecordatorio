package com.mirecordatorio.app.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pruebas de la regla que más daño hace si falla: la recurrencia diaria.
 * Se fija la zona para que el resultado no dependa del teléfono de prueba.
 */
class ReminderTimeUtilsTest {

    private val lima: ZoneId = ZoneId.of("America/Lima")

    @Test
    fun `la hora elegida se convierte al instante esperado`() {
        val millis = ReminderTimeUtils.toMillis(
            date = LocalDate.of(2026, 12, 10),
            time = LocalTime.of(8, 0),
            zone = lima
        )
        val back = ReminderTimeUtils.toLocalDateTime(millis, lima)
        assertEquals(LocalDate.of(2026, 12, 10), back.toLocalDate())
        assertEquals(LocalTime.of(8, 0), back.toLocalTime())
    }

    @Test
    fun `si al confirmar ya paso la hora de hoy, el diario salta a manana`() {
        // Programado hoy 08:00; se confirma hoy 09:30 -> manana 08:00.
        val scheduled = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 10), LocalTime.of(8, 0), lima
        )
        val now = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 10), LocalTime.of(9, 30), lima
        )

        val next = ReminderTimeUtils.nextDailyTriggerAfter(scheduled, now, lima)
        val nextDateTime = ReminderTimeUtils.toLocalDateTime(next, lima)

        assertEquals(LocalDate.of(2026, 12, 11), nextDateTime.toLocalDate())
        assertEquals(LocalTime.of(8, 0), nextDateTime.toLocalTime())
    }

    @Test
    fun `si la ocurrencia guardada ya es futura, no se suma un dia de mas`() {
        // Guardado manana 08:00; "ahora" es hoy 07:00 -> sigue manana 08:00.
        val scheduled = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 11), LocalTime.of(8, 0), lima
        )
        val now = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 10), LocalTime.of(7, 0), lima
        )

        val next = ReminderTimeUtils.nextDailyTriggerAfter(scheduled, now, lima)

        assertEquals(scheduled, next)
    }

    @Test
    fun `una ocurrencia atrasada dos dias se repara al proximo futuro`() {
        // Telefono apagado dos dias: guardado 10/12 08:00, ahora 12/12 09:00
        // -> 13/12 08:00, nunca un instante pasado (evita bucle de alarmas).
        val scheduled = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 10), LocalTime.of(8, 0), lima
        )
        val now = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 12), LocalTime.of(9, 0), lima
        )

        val next = ReminderTimeUtils.nextDailyTriggerAfter(scheduled, now, lima)
        val nextDateTime = ReminderTimeUtils.toLocalDateTime(next, lima)

        assertEquals(LocalDate.of(2026, 12, 13), nextDateTime.toLocalDate())
        assertEquals(LocalTime.of(8, 0), nextDateTime.toLocalTime())
    }

    @Test
    fun `lunes a viernes salta el fin de semana`() {
        // Viernes 11/12/2026 08:00 ya atendido (ahora 09:00) -> lunes 14/12 08:00.
        val scheduled = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 11), LocalTime.of(8, 0), lima
        )
        val now = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 11), LocalTime.of(9, 0), lima
        )

        val next = ReminderTimeUtils.nextOccurrenceAfter(scheduled, "weekdays", now, lima)
        val nextDateTime = ReminderTimeUtils.toLocalDateTime(next, lima)

        assertEquals(LocalDate.of(2026, 12, 14), nextDateTime.toLocalDate())
        assertEquals(LocalTime.of(8, 0), nextDateTime.toLocalTime())
    }

    @Test
    fun `cada semana suma siete dias`() {
        // Jueves 10/12 atendido 09:30 -> jueves 17/12 08:00.
        val scheduled = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 10), LocalTime.of(8, 0), lima
        )
        val now = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 10), LocalTime.of(9, 30), lima
        )

        val next = ReminderTimeUtils.nextOccurrenceAfter(scheduled, "weekly", now, lima)
        val nextDateTime = ReminderTimeUtils.toLocalDateTime(next, lima)

        assertEquals(LocalDate.of(2026, 12, 17), nextDateTime.toLocalDate())
        assertEquals(LocalTime.of(8, 0), nextDateTime.toLocalTime())
    }

    @Test
    fun `una vez no se recorre sola`() {
        val scheduled = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 10), LocalTime.of(8, 0), lima
        )
        val now = ReminderTimeUtils.toMillis(
            LocalDate.of(2026, 12, 10), LocalTime.of(9, 30), lima
        )

        val next = ReminderTimeUtils.nextOccurrenceAfter(scheduled, "once", now, lima)

        assertEquals(scheduled, next)
    }
}
