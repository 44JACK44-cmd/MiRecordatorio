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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirecordatorio.app.R
import com.mirecordatorio.app.ui.theme.MiGoldGradient
import com.mirecordatorio.app.ui.theme.MiNavyDeep
import com.mirecordatorio.app.core.ReminderTimeUtils
import com.mirecordatorio.app.data.AppSettings
import com.mirecordatorio.app.data.Recurrence
import com.mirecordatorio.app.data.ReminderCategory
import com.mirecordatorio.app.data.ReminderEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formulario «Nuevo / Editar recordatorio» en 6 pasos, como el prototipo v4:
 * 1 qué recordar · 2 detalle · 3 tipo · 4 cuándo · 5 cada cuándo · 6 importancia.
 */
@Composable
fun ReminderFormScreen(
    viewModel: ReminderViewModel,
    editing: ReminderEntity?,
    formKey: Int,
    settings: AppSettings,
    highContrast: Boolean,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onVoice: () -> Unit,
    onDeleteEditing: (ReminderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isEditModeInitial = editing != null

    var title by remember(formKey, editing?.id) { mutableStateOf(editing?.title ?: "") }
    var description by remember(formKey, editing?.id) { mutableStateOf(editing?.description ?: "") }
    var phoneNumber by remember(formKey, editing?.id) { mutableStateOf(editing?.phoneNumber ?: "") }
    var category by remember(formKey, editing?.id) {
        mutableStateOf(editing?.category ?: ReminderCategory.MED)
    }
    var recurrence by remember(formKey, editing?.id) {
        mutableStateOf(editing?.recurrence ?: Recurrence.ONCE)
    }
    var isImportant by remember(formKey, editing?.id) {
        mutableStateOf(editing?.isImportant ?: false)
    }
    var isActive by remember(formKey, editing?.id) {
        mutableStateOf(editing?.isEnabled ?: true)
    }
    val initialDateTime = remember(formKey, editing?.id) {
        if (editing != null) {
            ReminderTimeUtils.toLocalDateTime(editing.nextTriggerAtMillis)
        } else {
            LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)
        }
    }
    var selectedDate by remember(formKey, editing?.id) { mutableStateOf(initialDateTime.toLocalDate()) }
    var selectedHour by remember(formKey, editing?.id) { androidx.compose.runtime.mutableIntStateOf(initialDateTime.hour) }
    var selectedMinute by remember(formKey, editing?.id) { androidx.compose.runtime.mutableIntStateOf(initialDateTime.minute) }
    var saveError by remember(formKey, editing?.id) { mutableStateOf<String?>(null) }
    var asCopy by remember(formKey, editing?.id) { mutableStateOf(false) }
    var confirmDelete by remember(formKey, editing?.id) { mutableStateOf(false) }

    val editMode = isEditModeInitial && !asCopy
    val today = LocalDate.now()
    val tomorrow = today.plusDays(1)
    val quickTimes = listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(18, 0), LocalTime.of(20, 0))

    fun save() {
        if (title.isBlank()) {
            saveError = "Escriba primero qué debe recordar."
            return
        }
        val chosen = LocalDateTime.of(selectedDate, LocalTime.of(selectedHour, selectedMinute))
        val adjusted = if (recurrence == Recurrence.WEEKDAYS) {
            ReminderTimeUtils.adjustToWeekday(chosen)
        } else {
            chosen
        }
        if (!adjusted.isAfter(LocalDateTime.now())) {
            saveError = "Esa hora ya pasó. Elija una fecha y hora futuras."
            return
        }
        saveError = null
        if (editMode && editing != null) {
            viewModel.update(
                id = editing.id,
                title = title,
                description = description,
                phoneNumber = phoneNumber,
                category = category,
                date = selectedDate,
                time = LocalTime.of(selectedHour, selectedMinute),
                recurrence = recurrence,
                isImportant = isImportant,
                isEnabled = isActive
            ) { result ->
                result.fold(
                    onSuccess = { onSaved() },
                    onFailure = { saveError = it.message ?: "No se pudo guardar el recordatorio." }
                )
            }
        } else {
            viewModel.create(
                title = title,
                description = description,
                phoneNumber = phoneNumber,
                category = category,
                date = selectedDate,
                time = LocalTime.of(selectedHour, selectedMinute),
                recurrence = recurrence,
                isImportant = isImportant,
                isEnabled = isActive
            ) { result ->
                result.fold(
                    onSuccess = { onSaved() },
                    onFailure = { saveError = it.message ?: "No se pudo guardar el recordatorio." }
                )
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopHeader(
            title = if (editMode) "Editar recordatorio" else "Nuevo recordatorio",
            subtitle = if (editMode) "Ajuste lo que necesite" else "Paso a paso",
            onBack = onBack
        )

        // ---------- Paso 1 y 2: texto ----------
        StepCard(number = 1, title = "¿Qué debo recordar?") {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; saveError = null },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "¿Qué recordar?" },
                placeholder = {
                    Text("Ej.: Pastilla de la presión", color = scheme.onSurfaceVariant, fontSize = 18.sp)
                },
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = scheme.onSurface, fontSize = 18.sp, lineHeight = 28.sp
                ),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepNumber(2)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Detalle",
                    color = scheme.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Detalle opcional del recordatorio" },
                placeholder = {
                    Text("Ej.: Con un vaso de agua", color = scheme.onSurfaceVariant, fontSize = 18.sp)
                },
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = scheme.onSurface, fontSize = 18.sp, lineHeight = 28.sp
                ),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        }

        // ---------- Paso 3: tipo ----------
        StepCard(number = 3, title = "Tipo") {
            val gridCategories = listOf(
                ReminderCategory.MED, ReminderCategory.WATER, ReminderCategory.FOOD,
                ReminderCategory.MOVE, ReminderCategory.FAMILY, ReminderCategory.APPT
            )
            gridCategories.chunked(3).forEachIndexed { rowIndex, rowItems ->
                if (rowIndex > 0) Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { cat ->
                        CategoryChoice(
                            category = cat,
                            selected = category == cat,
                            highContrast = highContrast,
                            onClick = { category = cat },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            CategoryChoice(
                category = ReminderCategory.OTHER,
                selected = category == ReminderCategory.OTHER,
                highContrast = highContrast,
                onClick = { category = ReminderCategory.OTHER },
                modifier = Modifier.fillMaxWidth(),
                wide = true
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = category.bg
            ) {
                Text(
                    text = "Sugerencia: ${category.recommendation}",
                    color = category.ink,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 11.dp)
                )
            }
            if (category == ReminderCategory.FAMILY) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' || ch == '-' || ch == '(' || ch == ')' }.take(24) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Teléfono para llamada rápida (opcional)" },
                    label = { Text("Teléfono (opcional)", fontSize = 18.sp) },
                    placeholder = { Text("Ej.: +51 987 654 321", fontSize = 19.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = scheme.onSurface, fontSize = 18.sp),
                    singleLine = true,
                    shape = RoundedCornerShape(15.dp),
                    colors = fieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                Text(
                    "Al guardar, podrá llamar desde el recordatorio o su aviso.",
                    color = scheme.onSurfaceVariant,
                    fontSize = 18.sp,
                    lineHeight = 24.sp
                )
            }
        }

        // ---------- Paso 4: cuándo ----------
        StepCard(number = 4, title = "¿Cuándo?") {
            val dayIndex = when (selectedDate) {
                today -> 0
                tomorrow -> 1
                else -> -1
            }
            SegmentedControl(
                options = listOf("Hoy", "Mañana"),
                selectedIndex = dayIndex,
                onSelect = { index -> selectedDate = if (index == 0) today else tomorrow },
                contentDescription = "Fecha rápida: hoy o mañana"
            )
            Spacer(modifier = Modifier.height(14.dp))
            DateField(
                label = "Fecha",
                date = selectedDate,
                onPicked = { selectedDate = it }
            )
            Spacer(modifier = Modifier.height(12.dp))
            TimeField(
                label = "Hora",
                hour = selectedHour,
                minute = selectedMinute,
                onPicked = { hour, minute -> selectedHour = hour; selectedMinute = minute }
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                quickTimes.forEach { quick ->
                    val selected = selectedHour == quick.hour && selectedMinute == quick.minute
                    if (selected) {
                        Button(
                            onClick = { selectedHour = quick.hour; selectedMinute = quick.minute },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scheme.primary,
                                contentColor = scheme.onPrimary
                            )
                        ) {
                            Text(
                                quick.format(DateTimeFormatter.ofPattern("h:mm a", Locale("es", "PE"))),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { selectedHour = quick.hour; selectedMinute = quick.minute },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, scheme.outlineVariant)
                        ) {
                            Text(
                                quick.format(DateTimeFormatter.ofPattern("h:mm a", Locale("es", "PE"))),
                                color = scheme.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // ---------- Paso 5: recurrencia ----------
        StepCard(number = 5, title = "Repetición") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Recurrence.entries.forEach { option ->
                    val selected = recurrence == option
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                onClick = { recurrence = option },
                                role = Role.RadioButton
                            )
                            .semantics { contentDescription = option.etiqueta },
                        shape = RoundedCornerShape(15.dp),
                        color = if (selected) scheme.primaryContainer else scheme.surface,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) scheme.primary else scheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { recurrence = option },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = scheme.primary,
                                    unselectedColor = scheme.outline
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = option.etiqueta,
                                color = scheme.onSurface,
                                fontSize = 18.sp,
                                lineHeight = 27.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // ---------- Paso 6: importancia ----------
        StepCard(number = 6, title = "Importancia") {
            ToggleRow(
                checked = isImportant,
                onCheckedChange = { isImportant = it },
                iconRes = R.drawable.ic_alert,
                iconTint = scheme.error,
                title = "Recordatorio importante",
                description = "Se avisará aunque esté en horario de silencio.",
                switchDescription = "Recordatorio importante"
            )
            ToggleRow(
                checked = isActive,
                onCheckedChange = { isActive = it },
                iconRes = R.drawable.ic_check,
                iconTint = scheme.primary,
                title = "Recordatorio activo",
                description = "Si lo desactiva, no sonará hasta que lo active de nuevo.",
                switchDescription = "Recordatorio activo"
            )
        }

        if (saveError != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = scheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedIcon("alert", contentDescription = null, tint = scheme.onErrorContainer, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = saveError.orEmpty(),
                        color = scheme.onErrorContainer,
                        fontSize = 19.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        BigPrimaryButton(
            text = if (editMode) "Guardar cambios" else "Guardar recordatorio",
            iconRes = R.drawable.ic_check,
            onClick = { save() }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp),
                shape = RoundedCornerShape(15.dp),
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Text("Cancelar", color = scheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            }
            if (editMode) {
                OutlinedButton(
                    onClick = { asCopy = true; saveError = null },
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .semantics { contentDescription = "Duplicar como recordatorio nuevo" },
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, scheme.outlineVariant)
                ) {
                    AnimatedIcon("copy", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(25.dp))
                    Spacer(modifier = Modifier.width(7.dp))
                    Text("Duplicar", color = scheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                OutlinedButton(
                    onClick = onVoice,
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .semantics { contentDescription = "Usar voz para crear el recordatorio" },
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, scheme.outlineVariant)
                ) {
                    AnimatedIcon("mic", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(25.dp))
                    Spacer(modifier = Modifier.width(7.dp))
                    Text("Usar voz", color = scheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (editMode && editing != null) {
            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .semantics { contentDescription = "Borrar este recordatorio" },
                shape = RoundedCornerShape(15.dp),
                border = BorderStroke(1.dp, scheme.error)
            ) {
                AnimatedIcon("trash", contentDescription = null, tint = scheme.error, modifier = Modifier.size(25.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Borrar este recordatorio", color = scheme.error, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            }

            if (confirmDelete) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "¿Borrar «${editing.title}»?",
                            color = scheme.onErrorContainer,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onDeleteEditing(editing) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp),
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
                                    .height(58.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(2.dp, scheme.primary)
                            ) {
                                Text("Cancelar", color = scheme.primary, fontSize = 19.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCard(
    number: Int,
    title: String,
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepNumber(number)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    color = scheme.onSurface,
                    fontSize = 22.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun StepNumber(number: Int) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(MiGoldGradient, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            color = MiNavyDeep,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun CategoryChoice(
    category: ReminderCategory,
    selected: Boolean,
    highContrast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    wide: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .height(if (wide) 68.dp else 98.dp)
            .semantics {
                contentDescription = category.nombre
                this.selected = selected
            },
        shape = RoundedCornerShape(17.dp),
        color = if (selected && !highContrast) scheme.primaryContainer else scheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) scheme.primary else scheme.outlineVariant
        ),
        onClick = onClick
    ) {
      Box(modifier = Modifier.fillMaxWidth()) {
        if (wide) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryTile(category = category, sizeDp = 46, iconDp = 26, highContrast = highContrast)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = category.nombre,
                    color = scheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CategoryTile(category = category, sizeDp = 46, iconDp = 26, highContrast = highContrast)
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = category.nombre,
                    color = scheme.onSurface,
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(27.dp)
                    .background(scheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AnimatedIcon("check", contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(17.dp))
            }
        }
      }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    cursorColor = MaterialTheme.colorScheme.primary
)
