package com.mirecordatorio.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Image
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.mirecordatorio.app.R
import com.mirecordatorio.app.core.ReminderTimeUtils
import com.mirecordatorio.app.data.AppSettings
import com.mirecordatorio.app.data.HistoryEntity
import com.mirecordatorio.app.data.ReminderEntity
import com.mirecordatorio.app.data.DailyRecommendation

enum class ListFilter(val etiqueta: String) {
    TODAY("Hoy"),
    PENDING("Pendientes"),
    ALL("Todos"),
    HISTORY("Historial"),
    CALENDAR("Calendario")
}

/**
 * Lista del prototipo v4: buscador + filtros Hoy/Pendientes/Todos/Historial
 * y las tarjetas con acciones según estado.
 */
@Composable
fun ListScreen(
    enabledReminders: List<ReminderEntity>,
    allReminders: List<ReminderEntity>,
    history: List<HistoryEntity>,
    dailyRecommendation: DailyRecommendation,
    settings: AppSettings,
    highContrast: Boolean,
    nowMillis: Long,
    filter: ListFilter,
    onFilterChange: (ListFilter) -> Unit,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onDone: (ReminderEntity) -> Unit,
    onSnooze: (ReminderEntity) -> Unit,
    onActivate: (ReminderEntity) -> Unit,
    onEdit: (ReminderEntity) -> Unit,
    onDelete: (ReminderEntity) -> Unit,
    onUndo: (HistoryEntity) -> Unit,
    onEditHistory: (HistoryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var visibleMonth by remember { mutableStateOf(YearMonth.now()) }
    val cleanQuery = query.trim().lowercase()
    fun matches(reminder: ReminderEntity): Boolean =
        cleanQuery.isEmpty() || (reminder.title + " " + reminder.description + " " +
            reminder.category.nombre).lowercase().contains(cleanQuery)
    fun matchesHistory(entry: HistoryEntity): Boolean =
        cleanQuery.isEmpty() || (entry.title + " " + entry.description + " " +
            entry.category.nombre).lowercase().contains(cleanQuery)

    val pendingCount = enabledReminders.size

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TopHeader(
            title = "Recordatorios",
            subtitle = "$pendingCount ${if (pendingCount == 1) "pendiente" else "pendientes"}",
            onBack = onBack
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Buscar" },
            placeholder = {
                Text(
                    "Buscar",
                    color = scheme.onSurfaceVariant,
                    fontSize = 20.sp
                )
            },
            leadingIcon = {
                AnimatedIcon("search", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(28.dp))
            },
            textStyle = androidx.compose.ui.text.TextStyle(
                color = scheme.onSurface,
                fontSize = 20.sp,
                lineHeight = 28.sp
            ),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = scheme.surface,
                unfocusedContainerColor = scheme.surface,
                focusedBorderColor = scheme.primary,
                unfocusedBorderColor = scheme.outline,
                cursorColor = scheme.primary
            )
        )

        // Filtros en dos filas, botones de 56dp (como el prototipo).
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterButton(
                    label = ListFilter.TODAY.etiqueta,
                    selected = filter == ListFilter.TODAY,
                    onClick = { onFilterChange(ListFilter.TODAY) },
                    modifier = Modifier.weight(1f)
                )
                FilterButton(
                    label = ListFilter.PENDING.etiqueta,
                    selected = filter == ListFilter.PENDING,
                    onClick = { onFilterChange(ListFilter.PENDING) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterButton(
                    label = ListFilter.ALL.etiqueta,
                    selected = filter == ListFilter.ALL,
                    onClick = { onFilterChange(ListFilter.ALL) },
                    modifier = Modifier.weight(1f)
                )
                FilterButton(
                    label = ListFilter.HISTORY.etiqueta,
                    selected = filter == ListFilter.HISTORY,
                    onClick = { onFilterChange(ListFilter.HISTORY) },
                    modifier = Modifier.weight(1f)
                )
            }
            FilterButton(
                label = ListFilter.CALENDAR.etiqueta,
                selected = filter == ListFilter.CALENDAR,
                onClick = { onFilterChange(ListFilter.CALENDAR) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (filter) {
            ListFilter.CALENDAR -> {
                MonthCalendar(
                    month = visibleMonth,
                    selectedDate = selectedDate,
                    reminders = allReminders,
                    onMonthChange = { visibleMonth = it },
                    onDateSelected = { selectedDate = it }
                )
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es", "PE")))
                        .replaceFirstChar { it.titlecase(Locale("es", "PE")) },
                    color = scheme.onSurface,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                val items = allReminders
                    .filter(::matches)
                    .filter { ReminderTimeUtils.toLocalDateTime(it.effectiveTriggerAtMillis).toLocalDate() == selectedDate }
                    .sortedBy { it.effectiveTriggerAtMillis }
                if (items.isEmpty()) {
                    EmptyState(
                        message = "No hay recordatorios para este día.",
                        highContrast = highContrast,
                        showCreate = true,
                        onCreate = onCreate
                    )
                } else {
                    items.forEach { reminder ->
                        ReminderCard(
                            reminder = reminder,
                            dailyRecommendation = dailyRecommendation,
                            nowMillis = nowMillis,
                            highContrast = highContrast,
                            snoozeMinutes = settings.snoozeMinutes,
                            onDone = onDone,
                            onSnooze = onSnooze,
                            onActivate = onActivate,
                            onEdit = onEdit,
                            onDelete = onDelete
                        )
                    }
                }
            }

            ListFilter.HISTORY -> {
                val items = history.filter(::matchesHistory)
                if (items.isEmpty()) {
                    EmptyState(
                        message = if (cleanQuery.isNotEmpty()) {
                            "Sin resultados."
                        } else {
                            "Aún nada completado."
                        },
                        highContrast = highContrast,
                        showCreate = false,
                        onCreate = onCreate
                    )
                } else {
                    items.forEach { entry ->
                        HistoryCard(
                            entry = entry,
                            nowMillis = nowMillis,
                            highContrast = highContrast,
                            onUndo = onUndo,
                            onEdit = onEditHistory
                        )
                    }
                }
            }

            ListFilter.ALL -> {
                val items = allReminders
                    .filter(::matches)
                    .sortedWith(
                        compareByDescending<ReminderEntity> { it.isEnabled }
                            .thenBy { it.effectiveTriggerAtMillis }
                    )
                if (items.isEmpty()) {
                    EmptyState(
                        message = if (cleanQuery.isNotEmpty()) {
                            "Sin resultados."
                        } else {
                            "Aún no tiene recordatorios."
                        },
                        highContrast = highContrast,
                        showCreate = true,
                        onCreate = onCreate
                    )
                } else {
                    items.forEach { reminder ->
                        ReminderCard(
                            reminder = reminder,
                            dailyRecommendation = dailyRecommendation,
                            nowMillis = nowMillis,
                            highContrast = highContrast,
                            snoozeMinutes = settings.snoozeMinutes,
                            onDone = onDone,
                            onSnooze = onSnooze,
                            onActivate = onActivate,
                            onEdit = onEdit,
                            onDelete = onDelete
                        )
                    }
                }
            }

            ListFilter.PENDING -> {
                val items = enabledReminders
                    .filter(::matches)
                    .sortedBy { it.effectiveTriggerAtMillis }
                if (items.isEmpty()) {
                    EmptyState(
                        message = "Nada pendiente.",
                        highContrast = highContrast,
                        showCreate = true,
                        onCreate = onCreate
                    )
                } else {
                    items.forEach { reminder ->
                        ReminderCard(
                            reminder = reminder,
                            dailyRecommendation = dailyRecommendation,
                            nowMillis = nowMillis,
                            highContrast = highContrast,
                            snoozeMinutes = settings.snoozeMinutes,
                            onDone = onDone,
                            onSnooze = onSnooze,
                            onActivate = onActivate,
                            onEdit = onEdit,
                            onDelete = onDelete
                        )
                    }
                }
            }

            ListFilter.TODAY -> {
                val items = enabledReminders
                    .filter { ReminderTimeUtils.isSameDay(it.effectiveTriggerAtMillis, nowMillis) }
                    .filter(::matches)
                    .sortedBy { it.effectiveTriggerAtMillis }
                if (items.isEmpty()) {
                    EmptyState(
                        message = "Nada para hoy.",
                        highContrast = highContrast,
                        showCreate = true,
                        onCreate = onCreate
                    )
                } else {
                    items.forEach { reminder ->
                        ReminderCard(
                            reminder = reminder,
                            dailyRecommendation = dailyRecommendation,
                            nowMillis = nowMillis,
                            highContrast = highContrast,
                            snoozeMinutes = settings.snoozeMinutes,
                            onDone = onDone,
                            onSnooze = onSnooze,
                            onActivate = onActivate,
                            onEdit = onEdit,
                            onDelete = onDelete
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun MonthCalendar(
    month: YearMonth,
    selectedDate: LocalDate,
    reminders: List<ReminderEntity>,
    onMonthChange: (YearMonth) -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val monthTitle = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale("es", "PE")))
        .replaceFirstChar { it.titlecase(Locale("es", "PE")) }
    val firstCell = month.atDay(1).dayOfWeek.value - 1 // semana empieza lunes
    val cellCount = ((firstCell + month.lengthOfMonth() + 6) / 7) * 7
    val weekdays = listOf("L", "M", "X", "J", "V", "S", "D")

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { onMonthChange(month.minusMonths(1)) },
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("‹", fontSize = 28.sp, fontWeight = FontWeight.Bold) }
                Text(
                    text = monthTitle,
                    color = scheme.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                TextButton(
                    onClick = { onMonthChange(month.plusMonths(1)) },
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("›", fontSize = 28.sp, fontWeight = FontWeight.Bold) }
            }
            Row {
                weekdays.forEach { day ->
                    Text(
                        text = day,
                        color = scheme.onSurfaceVariant,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.weight(1f).padding(vertical = 6.dp)
                    )
                }
            }
            (0 until cellCount).chunked(7).forEach { week ->
                Row {
                    week.forEach { cell ->
                        val dayNumber = cell - firstCell + 1
                        if (dayNumber in 1..month.lengthOfMonth()) {
                            val date = month.atDay(dayNumber)
                            val isSelected = date == selectedDate
                            val hasReminder = reminders.any {
                                ReminderTimeUtils.toLocalDateTime(it.effectiveTriggerAtMillis).toLocalDate() == date
                            }
                            Surface(
                                onClick = { onDateSelected(date) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .semantics {
                                        contentDescription = date.format(DateTimeFormatter.ofPattern("d MMMM", Locale("es", "PE"))) +
                                            if (hasReminder) ", tiene recordatorios" else ", sin recordatorios"
                                        selected = isSelected
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) scheme.primaryContainer else Color.Transparent
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNumber.toString(),
                                        color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                                        fontSize = 18.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .background(
                                                if (hasReminder) scheme.secondary else Color.Transparent,
                                                RoundedCornerShape(2.dp)
                                            )
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(48.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(58.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary
            )
        ) {
            Text(label, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(58.dp),
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(1.dp, scheme.outlineVariant)
        ) {
            Text(label, color = scheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EmptyState(
    message: String,
    highContrast: Boolean,
    showCreate: Boolean,
    onCreate: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = scheme.surface,
        border = BorderStroke(if (highContrast) 2.dp else 1.dp, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(com.mirecordatorio.app.R.drawable.photo_pills),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Sin resultados",
                color = scheme.onSurface,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                color = scheme.onSurfaceVariant,
                fontSize = 19.sp,
                lineHeight = 27.sp
            )
            if (showCreate) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onCreate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    )
                ) {
                    AnimatedIcon("plus", contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text("Crear recordatorio", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
