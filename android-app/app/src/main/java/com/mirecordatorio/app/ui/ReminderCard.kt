package com.mirecordatorio.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirecordatorio.app.R
import com.mirecordatorio.app.core.ReminderTimeUtils
import com.mirecordatorio.app.data.HistoryEntity
import com.mirecordatorio.app.data.HistoryStatus
import com.mirecordatorio.app.data.DailyRecommendation
import com.mirecordatorio.app.data.ReminderEntity

/** Estado visible de la próxima ocurrencia de un recordatorio activo. */
fun occurrenceStatusOf(reminder: ReminderEntity, nowMillis: Long): OccurrenceStatus = when {
    !reminder.isEnabled -> OccurrenceStatus.PAUSED
    reminder.snoozedUntilMillis != null &&
        reminder.snoozedUntilMillis > nowMillis -> OccurrenceStatus.SNOOZED
    reminder.effectiveTriggerAtMillis < nowMillis -> OccurrenceStatus.OVERDUE
    else -> OccurrenceStatus.PENDING
}

/**
 * Tarjeta de recordatorio del prototipo v4, con acciones según el estado:
 * - Hoy / atrasado / pospuesto: «Ya lo hice», «Posponer», «Editar», «Borrar».
 * - Futuro: solo «Editar» y «Borrar».
 * - Pausado: «Activar», «Editar», «Borrar».
 * Borrar pide confirmación dentro de la tarjeta, como en el prototipo.
 */
@Composable
fun ReminderCard(
    reminder: ReminderEntity,
    dailyRecommendation: DailyRecommendation,
    nowMillis: Long,
    highContrast: Boolean,
    snoozeMinutes: Int,
    onDone: (ReminderEntity) -> Unit,
    onSnooze: (ReminderEntity) -> Unit,
    onActivate: (ReminderEntity) -> Unit,
    onEdit: (ReminderEntity) -> Unit,
    onDelete: (ReminderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val status = occurrenceStatusOf(reminder, nowMillis)
    val onlineAdviceApplies = dailyRecommendation.updatedAtMillis > 0L && when (reminder.categoryKey) {
        "food", "water" -> dailyRecommendation.title == "Alimentación e hidratación"
        "move" -> dailyRecommendation.title == "Movimiento a su ritmo"
        else -> false
    }
    val recommendationText = if (onlineAdviceApplies) {
        dailyRecommendation.text
    } else {
        reminder.category.recommendation
    }
    val effective = reminder.effectiveTriggerAtMillis
    val isToday = ReminderTimeUtils.isSameDay(effective, nowMillis)
    val actionable = status == OccurrenceStatus.OVERDUE ||
        status == OccurrenceStatus.SNOOZED || (status == OccurrenceStatus.PENDING && isToday)
    var confirmDelete by remember(reminder.id) { mutableStateOf(false) }

    val metaText = buildString {
        append(ReminderTimeUtils.formatHumanDate(effective, nowMillis))
        append(" · ")
        append(ReminderTimeUtils.formatTime(effective))
        append(" · ")
        append(reminder.recurrence.shortLabel)
        if (status == OccurrenceStatus.SNOOZED && reminder.snoozedUntilMillis != null) {
            append(" · Hasta ")
            append(ReminderTimeUtils.formatTime(reminder.snoozedUntilMillis))
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Recordatorio: ${reminder.title}. $metaText. " +
                    "Estado: ${status.etiqueta}."
            },
        shape = RoundedCornerShape(24.dp),
        color = scheme.surface,
        border = BorderStroke(if (highContrast) 2.dp else 1.dp, scheme.outlineVariant),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(52.dp)
                        .background(reminder.category.ink, RoundedCornerShape(3.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                CategoryTile(
                    category = reminder.category,
                    sizeDp = 52,
                    iconDp = 30,
                    highContrast = highContrast
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = reminder.title,
                            color = scheme.onSurface,
                            fontSize = 20.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusChip(status)
                    }
                    if (reminder.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = reminder.description,
                            color = scheme.onSurfaceVariant,
                            fontSize = 18.sp,
                            lineHeight = 24.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = metaText,
                        color = scheme.onSurfaceVariant,
                        fontSize = 18.sp,
                        lineHeight = 25.sp
                    )
                    if (reminder.isImportant) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ImportantBadge()
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = reminder.category.bg
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedIcon("sparkles", contentDescription = null, tint = reminder.category.ink, modifier = Modifier.size(21.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = recommendationText,
                            color = reminder.category.ink,
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (onlineAdviceApplies) {
                            Text(
                                text = "Fuente: ${dailyRecommendation.sourceName}",
                                color = reminder.category.ink.copy(alpha = 0.85f),
                                fontSize = 15.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when {
                status == OccurrenceStatus.PAUSED -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onActivate(reminder) },
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .semantics { contentDescription = "Activar: ${reminder.title}" },
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scheme.primaryContainer,
                                contentColor = scheme.onPrimaryContainer
                            )
                        ) {
                            ActionIcon(R.drawable.ic_check, scheme.onPrimaryContainer)
                            ActionLabel("Activar")
                        }
                        CardActionButton(
                            label = "Editar",
                            iconRes = R.drawable.ic_edit,
                            onClick = { onEdit(reminder) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    DeleteButton(
                        title = reminder.title,
                        onClick = { confirmDelete = true }
                    )
                }

                actionable -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onDone(reminder) },
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .semantics { contentDescription = "Ya lo hice: ${reminder.title}" },
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scheme.primary,
                                contentColor = scheme.onPrimary
                            )
                        ) {
                            ActionIcon(R.drawable.ic_check, scheme.onPrimary)
                            ActionLabel("Ya lo hice")
                        }
                        CardActionButton(
                            label = "Posponer",
                            iconRes = R.drawable.ic_clock,
                            onClick = { onSnooze(reminder) },
                            modifier = Modifier.weight(1f),
                            description = "Posponer ${reminder.title} por $snoozeMinutes minutos"
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CardActionButton(
                            label = "Editar",
                            iconRes = R.drawable.ic_edit,
                            onClick = { onEdit(reminder) },
                            modifier = Modifier.weight(1f)
                        )
                        DeleteButton(
                            title = reminder.title,
                            onClick = { confirmDelete = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CardActionButton(
                            label = "Editar",
                            iconRes = R.drawable.ic_edit,
                            onClick = { onEdit(reminder) },
                            modifier = Modifier.weight(1f)
                        )
                        DeleteButton(
                            title = reminder.title,
                            onClick = { confirmDelete = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (reminder.categoryKey == "family" && reminder.phoneNumber.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val dial = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", reminder.phoneNumber, null))
                        runCatching { context.startActivity(dial) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .semantics { contentDescription = "Llamar al número guardado para ${reminder.title}" },
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, scheme.primary)
                ) {
                    ActionIcon(R.drawable.ic_phone, scheme.primary)
                    ActionLabel("Llamar", color = scheme.primary)
                }
            }

            if (confirmDelete) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "¿Borrar «${reminder.title}»?",
                            color = scheme.onErrorContainer,
                            fontSize = 20.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    confirmDelete = false
                                    onDelete(reminder)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.error,
                                    contentColor = scheme.onError
                                )
                            ) {
                                Text("Sí, borrar", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { confirmDelete = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(2.dp, scheme.primary)
                            ) {
                                Text(
                                    "Cancelar",
                                    color = scheme.primary,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Fila del Historial: «Deshacer» y «Editar», como en el prototipo. */
@Composable
fun HistoryCard(
    entry: HistoryEntity,
    nowMillis: Long,
    highContrast: Boolean,
    onUndo: (HistoryEntity) -> Unit,
    onEdit: (HistoryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val done = entry.historyStatus == HistoryStatus.DONE
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "${entry.title}. " +
                    "${ReminderTimeUtils.formatHumanDate(entry.occurrenceAtMillis, nowMillis)} " +
                    "${ReminderTimeUtils.formatTime(entry.occurrenceAtMillis)}. " +
                    if (done) "Marcado como hecho." else "Omitido."
            },
        shape = RoundedCornerShape(20.dp),
        color = scheme.surface,
        border = BorderStroke(if (highContrast) 2.dp else 1.dp, scheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                CategoryTile(
                    category = entry.category,
                    sizeDp = 52,
                    iconDp = 30,
                    highContrast = highContrast
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = entry.title,
                            color = scheme.onSurface,
                            fontSize = 20.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusChip(if (done) OccurrenceStatus.DONE else OccurrenceStatus.SKIPPED)
                    }
                    Text(
                        text = buildString {
                            append(ReminderTimeUtils.formatHumanDate(entry.occurrenceAtMillis, nowMillis))
                            append(" · ")
                            append(ReminderTimeUtils.formatTime(entry.occurrenceAtMillis))
                            append(" · ")
                            append(if (done) "Marcado como hecho" else "Omitido")
                        },
                        color = scheme.onSurfaceVariant,
                        fontSize = 18.sp,
                        lineHeight = 25.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CardActionButton(
                    label = "Deshacer",
                    iconRes = R.drawable.ic_undo,
                    onClick = { onUndo(entry) },
                    modifier = Modifier.weight(1f),
                    description = "Deshacer: ${entry.title}"
                )
                CardActionButton(
                    label = "Editar",
                    iconRes = R.drawable.ic_edit,
                    onClick = { onEdit(entry) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CardActionButton(
    label: String,
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(58.dp)
            .semantics { if (description != null) contentDescription = description },
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        ActionIcon(iconRes, scheme.primary)
        ActionLabel(label, color = scheme.onSurface)
    }
}

@Composable
private fun DeleteButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .semantics { contentDescription = "Borrar: $title" },
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, scheme.error)
    ) {
        ActionIcon(R.drawable.ic_delete, scheme.error)
        ActionLabel("Borrar", color = scheme.error)
    }
}

@Composable
private fun ActionIcon(iconRes: Int, tint: androidx.compose.ui.graphics.Color) {
    AnimIconByRes(iconRes,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(25.dp)
    )
    Spacer(modifier = Modifier.width(7.dp))
}

@Composable
private fun ActionLabel(text: String, color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified) {
    Text(
        text = text,
        fontSize = 19.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (color == androidx.compose.ui.graphics.Color.Unspecified) {
            androidx.compose.ui.graphics.Color.Unspecified
        } else {
            color
        }
    )
}
