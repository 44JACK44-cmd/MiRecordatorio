package com.mirecordatorio.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirecordatorio.app.R
import com.mirecordatorio.app.data.ReminderCategory
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Estados de una ocurrencia, como las chips del prototipo v4. */
enum class OccurrenceStatus(val etiqueta: String) {
    PENDING("Pendiente"),
    OVERDUE("Atrasado"),
    SNOOZED("Pospuesto"),
    PAUSED("Pausado"),
    DONE("Hecho"),
    SKIPPED("Omitido")
}

@Composable
fun CategoryTile(
    category: ReminderCategory,
    modifier: Modifier = Modifier,
    sizeDp: Int = 52,
    iconDp: Int = 30,
    highContrast: Boolean = false
) {
    if (highContrast) {
        Box(
            modifier = modifier
                .size(sizeDp.dp)
                .background(Color.White, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            AnimIconByRes(category.iconRes,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(iconDp.dp)
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(sizeDp.dp)
                .background(category.bg, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            AnimIconByRes(category.iconRes,
                contentDescription = null,
                tint = category.ink,
                modifier = Modifier.size(iconDp.dp)
            )
        }
    }
}

@Composable
fun StatusChip(status: OccurrenceStatus, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (container, content, iconRes) = when (status) {
        OccurrenceStatus.DONE -> Triple(scheme.primaryContainer, scheme.onPrimaryContainer, R.drawable.ic_check)
        OccurrenceStatus.OVERDUE -> Triple(scheme.errorContainer, scheme.onErrorContainer, R.drawable.ic_alert)
        OccurrenceStatus.SNOOZED -> Triple(scheme.surfaceVariant, scheme.secondary, R.drawable.ic_clock)
        OccurrenceStatus.SKIPPED -> Triple(scheme.surfaceVariant, scheme.onSurfaceVariant, R.drawable.ic_close)
        OccurrenceStatus.PAUSED -> Triple(scheme.surfaceVariant, scheme.onSurfaceVariant, R.drawable.ic_clock)
        OccurrenceStatus.PENDING -> Triple(scheme.surfaceVariant, scheme.onSurfaceVariant, null)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = container,
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconRes != null) {
                AnimIconByRes(iconRes,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = status.etiqueta,
                color = content,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ImportantBadge(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = scheme.errorContainer,
        border = BorderStroke(1.dp, scheme.error)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedIcon("alert", contentDescription = null, tint = scheme.onErrorContainer, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Importante",
                color = scheme.onErrorContainer,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 12.dp)) {
        Box(
            modifier = Modifier
                .width(30.dp)
                .height(4.dp)
                .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { heading() }
        )
    }
}

/** Fila con interruptor grande y toda la fila tocable (no solo el pulgar). */
@Composable
fun ToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    iconRes: Int,
    iconTint: Color,
    title: String,
    description: String,
    switchDescription: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectable(
                selected = checked,
                onClick = { onCheckedChange(!checked) },
                role = Role.Switch
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimIconByRes(iconRes,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = scheme.onSurface,
                fontSize = 21.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold
            )
            // Estilo minimalista (tipo Reloj de Xiaomi): solo el título.
            @Suppress("UNUSED_EXPRESSION")
            description
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = switchDescription },
            colors = SwitchDefaults.colors(
                checkedThumbColor = scheme.onPrimary,
                checkedTrackColor = scheme.primary,
                checkedBorderColor = scheme.primary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = scheme.surfaceVariant,
                uncheckedBorderColor = scheme.outline
            )
        )
    }
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            if (selected) {
                Button(
                    onClick = { onSelect(index) },
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    )
                ) {
                    Text(label, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            } else {
                OutlinedButton(
                    onClick = { onSelect(index) },
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, scheme.outlineVariant)
                ) {
                    Text(
                        label,
                        color = scheme.onSurface,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Encabezado de pantalla secundaria: flecha atrás + título + subtítulo. */
@Composable
fun TopHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            shadowElevation = 1.dp
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(56.dp)
                    .semantics { contentDescription = "Volver" }
            ) {
                AnimatedIcon("arrow_left", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = scheme.onSurface,
                fontSize = 30.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            @Suppress("UNUSED_EXPRESSION")
            subtitle
        }
        trailing()
    }
}

/** Campo de fecha grande que abre el selector del sistema. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    date: LocalDate,
    onPicked: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var showPicker by remember { mutableStateOf(false) }
    val formatter = remember { DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es", "PE")) }

    Column(modifier = modifier) {
        Text(
            text = label,
            color = scheme.onSurfaceVariant,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = { showPicker = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .semantics { contentDescription = "$label: ${formatter.format(date)}. Toque para cambiarla." },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.dp, scheme.primary)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatter.format(date).replaceFirstChar { it.titlecase(Locale("es", "PE")) },
                    color = scheme.onSurface,
                    fontSize = 20.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                AnimatedIcon("cal", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(28.dp))
            }
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            onPicked(
                                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            )
                        }
                        showPicker = false
                    },
                    modifier = Modifier.height(60.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    )
                ) { Text("Aceptar", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }, modifier = Modifier.height(60.dp)) {
                    Text("Cancelar", fontSize = 20.sp, color = scheme.primary)
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

/** Campo de hora grande que abre el selector del sistema. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(
    label: String,
    hour: Int,
    minute: Int,
    onPicked: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var showPicker by remember { mutableStateOf(false) }
    val timeText = remember(hour, minute) {
        LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern("h:mm a", Locale("es", "PE")))
    }

    Column(modifier = modifier) {
        Text(
            text = label,
            color = scheme.onSurfaceVariant,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = { showPicker = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .semantics { contentDescription = "$label: $timeText. Toque para cambiarla." },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.dp, scheme.primary)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timeText,
                    color = scheme.onSurface,
                    fontSize = 20.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                AnimatedIcon("clock", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(28.dp))
            }
        }
    }

    if (showPicker) {
        val state = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = {
                Text(
                    text = "Elija la hora",
                    fontSize = 26.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
            },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(
                    onClick = {
                        onPicked(state.hour, state.minute)
                        showPicker = false
                    },
                    modifier = Modifier.height(60.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    )
                ) { Text("Aceptar", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }, modifier = Modifier.height(60.dp)) {
                    Text("Cancelar", fontSize = 20.sp, color = scheme.primary)
                }
            },
            containerColor = scheme.surface,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

/** Botón principal grande (azul marino, 72dp) con icono opcional. */
@Composable
fun BigPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary
) {
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = scheme.onPrimary
        )
    ) {
        if (iconRes != null) {
            AnimIconByRes(iconRes,
                contentDescription = null,
                tint = scheme.onPrimary,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

/** Fila de enlace de Ajustes: tile con icono + título/subtítulo + flecha. */
@Composable
fun ListLinkRow(
    iconRes: Int,
    tileBg: Color,
    tileInk: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highContrast: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$title. $subtitle" },
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface,
        border = BorderStroke(if (highContrast) 2.dp else 1.dp, scheme.outlineVariant),
        shadowElevation = 1.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(if (highContrast) Color.White else tileBg, RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                AnimIconByRes(iconRes,
                    contentDescription = null,
                    tint = if (highContrast) Color.Black else tileInk,
                    modifier = Modifier.size(29.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = scheme.onSurface,
                    fontSize = 21.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                @Suppress("UNUSED_EXPRESSION")
                subtitle
            }
            AnimatedIcon("chevron", contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
        }
    }
}

/** Flecha hacia abajo para selects (reutiliza el chevron girado). */
@Composable
fun DownChevron(modifier: Modifier = Modifier) {
    AnimatedIcon("chevron", contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = modifier
            .size(28.dp)
            .graphicsLayer { rotationZ = 90f })
}
