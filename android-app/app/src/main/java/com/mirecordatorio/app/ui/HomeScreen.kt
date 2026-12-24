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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Image
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirecordatorio.app.R
import com.mirecordatorio.app.core.ReminderTimeUtils
import com.mirecordatorio.app.data.AppSettings
import com.mirecordatorio.app.data.HistoryEntity
import com.mirecordatorio.app.data.HistoryStatus
import com.mirecordatorio.app.data.ReminderEntity
import com.mirecordatorio.app.ui.theme.MiGoldBright
import com.mirecordatorio.app.ui.theme.MiGoldPale
import com.mirecordatorio.app.ui.theme.MiGoldPale
import com.mirecordatorio.app.ui.theme.MiNavyDeep
import com.mirecordatorio.app.ui.theme.MiPrimaryGradient
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Inicio del prototipo v4: cabecera con «Voz», hero del próximo recordatorio,
 * estadísticas del día, línea «Hoy» (máx. 3) y consejo de voz.
 */
@Composable
fun HomeScreen(
    reminders: List<ReminderEntity>,
    history: List<HistoryEntity>,
    settings: AppSettings,
    highContrast: Boolean,
    nowMillis: Long,
    onVoice: () -> Unit,
    onCreate: () -> Unit,
    onSeeAll: () -> Unit,
    onDone: (ReminderEntity) -> Unit,
    onSnooze: (ReminderEntity) -> Unit,
    onEdit: (ReminderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val enabled = reminders.filter { it.isEnabled }
    val sorted = enabled.sortedBy { it.effectiveTriggerAtMillis }
    val next = sorted.firstOrNull()
    val todayReminders = enabled.filter { ReminderTimeUtils.isSameDay(it.effectiveTriggerAtMillis, nowMillis) }
    val overdueCount = todayReminders.count { it.effectiveTriggerAtMillis < nowMillis }
    val pendingCount = todayReminders.count { it.effectiveTriggerAtMillis >= nowMillis }
    val doneCount = history.count {
        it.historyStatus == HistoryStatus.DONE &&
            ReminderTimeUtils.isSameDay(it.actedAtMillis, nowMillis)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BrandHeader(onVoice = onVoice)

        // ---------- Hero ----------
        if (next == null) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = scheme.surface,
                border = BorderStroke(if (highContrast) 2.dp else 1.dp, scheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(scheme.primaryContainer, RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedIcon("check", contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(38.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "TODO AL DÍA",
                                color = scheme.secondary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                "No tiene recordatorios pendientes",
                                color = scheme.onSurface,
                                fontSize = 24.sp,
                                lineHeight = 31.sp,
                                fontWeight = FontWeight.Bold
                            )

                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    BigPrimaryButton(
                        text = "Crear recordatorio",
                        iconRes = R.drawable.ic_add,
                        onClick = onCreate
                    )
                }
            }
        } else {
            val status = occurrenceStatusOf(next, nowMillis)
            val isToday = ReminderTimeUtils.isSameDay(next.effectiveTriggerAtMillis, nowMillis)
            val actionable = status == OccurrenceStatus.OVERDUE ||
                status == OccurrenceStatus.SNOOZED || isToday
            val dateTime = ReminderTimeUtils.toLocalDateTime(next.effectiveTriggerAtMillis)
            val hm = dateTime.format(DateTimeFormatter.ofPattern("h:mm", Locale("es", "PE")))
            val ap = dateTime.format(DateTimeFormatter.ofPattern("a", Locale("es", "PE")))
                .lowercase(Locale("es", "PE"))

            val heroMain = if (highContrast) scheme.onSurface else Color.White
            val heroSoft = if (highContrast) scheme.onSurfaceVariant else Color.White.copy(alpha = 0.78f)
            val heroAccent = if (highContrast) scheme.secondary else MiGoldPale
            val heroDoneBg = if (highContrast) scheme.primary else MiGoldBright
            val heroDoneFg = if (highContrast) scheme.onPrimary else MiNavyDeep

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (highContrast) scheme.surface else Color.Transparent,
                border = BorderStroke(
                    if (highContrast) 2.dp else 1.dp,
                    if (highContrast) scheme.outlineVariant else Color.Transparent
                ),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
              Box(
                modifier = Modifier.then(
                    if (highContrast) Modifier
                    else Modifier.background(MiPrimaryGradient, RoundedCornerShape(28.dp))
                )
              ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        // Borde de acento premium (dorado) a la izquierda del hero.
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(84.dp)
                                .background(if (highContrast) scheme.secondary else MiGoldBright, RoundedCornerShape(3.dp))
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        CategoryTile(
                            category = next.category,
                            sizeDp = 64,
                            iconDp = 38,
                            highContrast = highContrast
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    status == OccurrenceStatus.OVERDUE -> "ATRASADO"
                                    isToday -> "SIGUIENTE"
                                    else -> "SIGUIENTE"
                                },
                                color = if (status == OccurrenceStatus.OVERDUE) {
                                    if (highContrast) scheme.error else Color(0xFFFFB59A)
                                } else heroAccent,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = hm,
                                    color = heroMain,
                                    fontSize = 52.sp,
                                    lineHeight = 56.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = " $ap",
                                    color = heroSoft,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Text(
                                text = next.title,
                                color = heroMain,
                                fontSize = 24.sp,
                                lineHeight = 31.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (next.description.isNotBlank()) {
                                Text(
                                    text = next.description,
                                    color = heroSoft,
                                    fontSize = 19.sp,
                                    lineHeight = 26.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    if (actionable) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onDone(next) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = heroDoneBg,
                                    contentColor = heroDoneFg
                                )
                            ) {
                                AnimatedIcon("check", contentDescription = null, tint = heroDoneFg, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ya lo hice", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onSnooze(next) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (highContrast) scheme.outlineVariant else Color.White.copy(alpha = 0.5f))
                            ) {
                                AnimatedIcon("clock", contentDescription = null, tint = heroMain, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Posponer ${settings.snoozeMinutes} min",
                                    color = heroMain,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onEdit(next) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (highContrast) scheme.outlineVariant else Color.White.copy(alpha = 0.5f))
                            ) {
                                AnimatedIcon("edit", contentDescription = null, tint = heroMain, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Ver recordatorio",
                                    color = heroMain,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            OutlinedButton(
                                onClick = onSeeAll,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (highContrast) scheme.outlineVariant else Color.White.copy(alpha = 0.5f))
                            ) {
                                AnimatedIcon("list", contentDescription = null, tint = heroMain, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Ver todos",
                                    color = heroMain,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${ReminderTimeUtils.formatHumanDate(next.effectiveTriggerAtMillis, nowMillis)} · ${next.recurrence.shortLabel}",
                            color = heroSoft,
                            fontSize = 18.sp,
                            lineHeight = 25.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (next.isImportant) ImportantBadge()
                    }
                }
              }
            }
        }

        // ---------- Estadísticas ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(value = pendingCount, label = "Por hacer", warn = false, iconName = "bell", modifier = Modifier.weight(1f))
            StatCard(value = doneCount, label = "Hechos", warn = false, iconName = "check", modifier = Modifier.weight(1f))
            StatCard(value = overdueCount, label = "Atrasados", warn = overdueCount > 0, iconName = "alert", modifier = Modifier.weight(1f))
        }

        // ---------- Hoy ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Hoy",
                color = scheme.onSurface,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            androidx.compose.material3.TextButton(
                onClick = onSeeAll,
                modifier = Modifier
                    .height(52.dp)
                    .semantics { contentDescription = "Ver todos los recordatorios" }
            ) {
                Text(
                    "Ver todos",
                    color = scheme.primary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (todayReminders.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = scheme.surface,
                border = BorderStroke(if (highContrast) 2.dp else 1.dp, scheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Nada para hoy.",
                        color = scheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onCreate,
                        modifier = Modifier.height(60.dp),
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        AnimatedIcon("plus", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Crear uno para hoy", color = scheme.onSurface, fontSize = 19.sp)
                    }
                }
            }
        } else {
            todayReminders
                .sortedBy { it.effectiveTriggerAtMillis }
                .take(3)
                .forEach { reminder ->
                    TimelineRow(
                        reminder = reminder,
                        nowMillis = nowMillis,
                        highContrast = highContrast,
                        onClick = { onEdit(reminder) }
                    )
                }
        }

        // ---------- Consejo de voz ----------
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = scheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedIcon("mic", contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(30.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Toque «Voz» y dígalo en voz alta.",
                    color = scheme.onPrimaryContainer,
                    fontSize = 18.sp,
                    lineHeight = 26.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BrandHeader(onVoice: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val todayText = remember {
        LocalDateTime.now().format(
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("es", "PE"))
        ).replaceFirstChar { it.titlecase(Locale("es", "PE")) }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MiPrimaryGradient, RoundedCornerShape(26.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.photo_senior),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mi Recordatorio",
                    color = Color.White,
                    fontSize = 28.sp,
                    lineHeight = 35.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = todayText,
                    color = MiGoldPale,
                    fontSize = 18.sp,
                    lineHeight = 24.sp
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                onClick = onVoice,
                modifier = Modifier.semantics { contentDescription = "Crear con voz" }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedIcon("mic", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Voz",
                        color = scheme.primary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(value: Int, label: String, warn: Boolean, iconName: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val accent = if (warn) scheme.error else scheme.secondary
    Surface(
        modifier = modifier.semantics { contentDescription = "$value $label" },
        shape = RoundedCornerShape(20.dp),
        color = if (warn) scheme.errorContainer else scheme.surface,
        border = BorderStroke(1.dp, if (warn) scheme.error else scheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
      Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .background(accent)
        )
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedIcon(iconName, contentDescription = null, tint = if (warn) scheme.onErrorContainer else scheme.primary, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value.toString(),
                color = if (warn) scheme.onErrorContainer else scheme.onSurface,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                color = if (warn) scheme.onErrorContainer else scheme.onSurfaceVariant,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
      }
    }
}

@Composable
private fun TimelineRow(
    reminder: ReminderEntity,
    nowMillis: Long,
    highContrast: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "${reminder.title} a las " +
                    "${ReminderTimeUtils.formatTime(reminder.effectiveTriggerAtMillis)}. " +
                    "Toque para verlo."
            },
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface,
        border = BorderStroke(if (highContrast) 2.dp else 1.dp, scheme.outlineVariant),
        shadowElevation = 1.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(48.dp)
                    .background(reminder.category.ink, RoundedCornerShape(3.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
            CategoryTile(
                category = reminder.category,
                sizeDp = 50,
                iconDp = 29,
                highContrast = highContrast
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    color = scheme.onSurface,
                    fontSize = 20.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${ReminderTimeUtils.formatTime(reminder.effectiveTriggerAtMillis)} · ${reminder.recurrence.shortLabel}",
                    color = scheme.onSurfaceVariant,
                    fontSize = 18.sp,
                    lineHeight = 24.sp
                )
            }
            StatusChip(occurrenceStatusOf(reminder, nowMillis))
        }
    }
}
