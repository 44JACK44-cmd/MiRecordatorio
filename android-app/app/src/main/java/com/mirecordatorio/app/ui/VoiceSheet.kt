package com.mirecordatorio.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mirecordatorio.app.R
import com.mirecordatorio.app.core.ReminderTimeUtils
import com.mirecordatorio.app.data.Recurrence
import com.mirecordatorio.app.data.ReminderCategory
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

/** Borrador que se propone tras escuchar/escribir: siempre revisable antes de guardar. */
data class VoiceDraft(
    val title: String,
    val description: String = "",
    val category: ReminderCategory,
    val date: LocalDate,
    val time: LocalTime,
    val recurrence: Recurrence,
    val isImportant: Boolean,
    val estimated: Boolean
)

/**
 * Interpreta una frase como «Recuérdame tomar la pastilla a las 8 de la mañana,
 * todos los días». Es deliberadamente conservador: lo que no entiende queda
 * como hora estimada y se muestra para revisar («Revise la hora»).
 */
fun parseVoiceText(raw: String, now: LocalDateTime = LocalDateTime.now()): VoiceDraft {
    val original = raw.trim()
    val lower = original.lowercase(Locale("es", "PE"))
    var working = " $lower "

    var estimated = false
    var dateTime: LocalDateTime? = null

    // "en 20 minutos" / "en 2 horas"
    val inPattern = Regex("""en\s+(\d{1,3})\s+(minutos?|horas?)""")
    val inMatch = inPattern.find(working)
    if (inMatch != null) {
        val amount = inMatch.groupValues[1].toIntOrNull() ?: 0
        val unit = inMatch.groupValues[2]
        dateTime = if (unit.startsWith("hora")) now.plusHours(amount.toLong())
        else now.plusMinutes(amount.toLong())
        dateTime = dateTime.withSecond(0).withNano(0)
        working = working.replace(inMatch.value, " ")
    }

    // Hora explícita con ":" o "a las 8", con número o palabra.
    if (dateTime == null) {
        val parsed = parseExplicitTime(working, now)
        if (parsed != null) {
            dateTime = parsed.first
            working = working.replace(parsed.second, " ")
        }
    }

    if (dateTime == null) {
        // Sin hora comprensible: próxima en punto, marcada como estimada.
        dateTime = now.plusHours(1).withMinute(0).withSecond(0).withNano(0)
        estimated = true
    }
    var resolved = dateTime
    if (!resolved.isAfter(now)) {
        resolved = resolved.plusDays(1)
        estimated = true
    }
    if (working.contains("mañana") || working.contains("manana")) {
        if (resolved.toLocalDate() == now.toLocalDate()) {
            resolved = resolved.plusDays(1)
        }
        working = working.replace("mañana", " ").replace("manana", " ")
    }

    val recurrence = when {
        working.contains("lunes a viernes") -> Recurrence.WEEKDAYS
        working.contains("todos los días") || working.contains("todos los dias") -> Recurrence.DAILY
        working.contains("cada semana") -> Recurrence.WEEKLY
        else -> Recurrence.ONCE
    }
    working = working
        .replace("lunes a viernes", " ")
        .replace("todos los días", " ")
        .replace("todos los dias", " ")
        .replace("cada semana", " ")

    val isImportant = working.contains("importante") || working.contains("urgente")
    working = working.replace("importante", " ").replace("urgente", " ")

    val category = when {
        listOf("pastilla", "tableta", "medicina", "medicamento", "tomar").any { working.contains(it) } &&
            !working.contains("agua") -> ReminderCategory.MED
        listOf("pastilla", "tableta", "medicina", "medicamento").any { working.contains(it) } -> ReminderCategory.MED
        working.contains("agua") -> ReminderCategory.WATER
        listOf("almorzar", "almuerzo", "comida", "cena", "desayuno").any { working.contains(it) } -> ReminderCategory.FOOD
        listOf("caminar", "ejercicio", "pasos").any { working.contains(it) } -> ReminderCategory.MOVE
        listOf("cita", "doctor", "médico", "medico").any { working.contains(it) } -> ReminderCategory.APPT
        listOf("llamar", "familia", "mamá", "papá", "mama", "papa").any { working.contains(it) } -> ReminderCategory.FAMILY
        else -> ReminderCategory.OTHER
    }

    val titleClean = working
        .replace(Regex("""^\s*(recuérdame|recuerdame|recuérdame que|recordatorio|no olvides|recuerda)\b"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
        .trim(' ', '.', ',', ';', ':')
        .replaceFirstChar { it.titlecase(Locale("es", "PE")) }

    return VoiceDraft(
        title = titleClean.ifBlank { original },
        category = category,
        date = resolved.toLocalDate(),
        time = resolved.toLocalTime(),
        recurrence = recurrence,
        isImportant = isImportant,
        estimated = estimated
    )
}

private fun parseExplicitTime(text: String, now: LocalDateTime): Pair<LocalDateTime, String>? {

    val colon = Regex("""(\d{1,2}):(\d{2})\s*(a\.?\s?m\.?|p\.?\s?m\.?|am|pm)?""")
        .find(text)
    if (colon != null) {
        val hour = applyAmPm(
            colon.groupValues[1].toIntOrNull() ?: return null,
            colon.groupValues.getOrNull(3).orEmpty()
        )
        val minute = colon.groupValues[2].toIntOrNull() ?: 0
        return LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour, minute)) to colon.value
    }

    val wordNumbers = mapOf(
        "uno" to 1, "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5,
        "seis" to 6, "siete" to 7, "ocho" to 8, "nueve" to 9, "diez" to 10,
        "once" to 11, "doce" to 12
    )
    val wordPattern = Regex(
        """a\s+las\s+(\d{1,2}|uno|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|once|doce)(?:\s*(?:y|:)?\s*(\d{2}))?\s*(de\s+la\s+mañana|de\s+la\s+tarde|de\s+la\s+noche|a\.?\s?m\.?|p\.?\s?m\.?|am|pm)?"""
    )
    val wordMatch = wordPattern.find(text)
    if (wordMatch != null) {
        val rawHour = wordMatch.groupValues[1]
        val hourNumber = rawHour.toIntOrNull() ?: wordNumbers[rawHour] ?: return null
        val hour = applyAmPm(hourNumber, wordMatch.groupValues.getOrNull(3).orEmpty())
        val minute = wordMatch.groupValues.getOrNull(2)?.toIntOrNull() ?: 0
        return LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour, minute)) to wordMatch.value
    }

    val bare = Regex("""(\d{1,2})\s+(de\s+la\s+mañana|de\s+la\s+tarde|de\s+la\s+noche)""")
        .find(text)
    if (bare != null) {
        val hour = applyAmPm(
            bare.groupValues[1].toIntOrNull() ?: return null,
            bare.groupValues[2]
        )
        return LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour, 0)) to bare.value
    }
    return null
}

private fun applyAmPm(hour: Int, periodRaw: String): Int {
    val period = periodRaw.lowercase(Locale("es", "PE"))
    val normalized = hour % 12
    return when {
        period.contains("mañana") || period.contains("manana") ||
            period.contains("a.m") || period.contains("am") && !period.contains("pm") -> {
            if (period.contains("a.m") || period == "am") normalized else normalized
        }
        period.contains("tarde") || period.contains("noche") ||
            period.contains("p.m") || period.contains("pm") -> normalized + 12
        else -> hour.coerceIn(0, 23)
    }
}

private fun hasMicPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

/**
 * Asistente de voz del prototipo: micrófono grande, texto editable,
 * botón «Entender» y borrador revisable con Guardar/Cambiar.
 * Si el reconocimiento no está disponible, se puede escribir y «Entender».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSheet(
    viewModel: ReminderViewModel,
    highContrast: Boolean,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var text by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf<VoiceDraft?>(null) }
    var listening by remember { mutableStateOf(false) }
    var status by remember {
        mutableStateOf("Toque el micrófono")
    }
    var saveError by remember { mutableStateOf<String?>(null) }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    val listener = remember {
        object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                listening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val heard = matches?.firstOrNull().orEmpty()
                if (heard.isNotBlank()) {
                    text = heard
                    draft = parseVoiceText(heard)
                    status = "Revíselo y guarde."
                } else {
                    status = "No se escuchó. Reintente."
                }
            }

            override fun onError(error: Int) {
                listening = false
                status = "No se escuchó. Reintente o escriba."
            }

            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(listener)
        onDispose {
            runCatching { recognizer?.cancel() }
            runCatching { recognizer?.destroy() }
        }
    }

    fun startListening() {
        val engine = recognizer
        if (engine == null) {
            status = "Sin voz aquí. Escríbalo."
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-PE")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        listening = true
        status = "Escuchando…"
        runCatching { engine.startListening(intent) }
            .onFailure {
                listening = false
                status = "No se escuchó. Reintente o escriba."
            }
    }

    val micPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startListening()
            } else {
                status = "Sin permiso. Escríbalo."
            }
        }

    val pulse = rememberInfiniteTransition(label = "micPulse")
    val micScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (listening) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micScale"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = scheme.surface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Asistente de voz",
                    color = scheme.onSurface,
                    fontSize = 27.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surfaceVariant,
                    onClick = onDismiss,
                    modifier = Modifier.semantics { contentDescription = "Cerrar voz" }
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(54.dp)) {
                        AnimatedIcon("x", contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(28.dp))
                    }
                }
            }

            Text(
                text = "Diga: «Recuérdame tomar la pastilla a las 8».",
                color = scheme.onSurfaceVariant,
                fontSize = 19.sp,
                lineHeight = 27.sp
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .graphicsLayer {
                            val s = if (listening) micScale else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .background(
                            if (listening) scheme.errorContainer else scheme.primaryContainer,
                            CircleShape
                        )
                        .clickable {
                            draft = null
                            saveError = null
                            if (listening) {
                                runCatching { recognizer?.cancel() }
                                listening = false
                                status = "Cancelado. Toque para hablar."
                            } else if (hasMicPermission(context)) {
                                startListening()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                        .semantics {
                            contentDescription = if (listening) {
                                "Escuchando. Toque para detener"
                            } else {
                                "Hablar. Toque el micrófono y diga su recordatorio"
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedIcon(if (listening) "mic_live" else "mic", contentDescription = null, tint = if (listening) scheme.onErrorContainer else scheme.primary, modifier = Modifier.size(56.dp))
                }
            }

            Text(
                text = status,
                color = if (listening) scheme.error else scheme.onSurfaceVariant,
                fontSize = 19.sp,
                lineHeight = 26.sp,
                fontWeight = if (listening) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )

            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    saveError = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Escriba el recordatorio" },
                placeholder = {
                    Text(
                        "O escriba el recordatorio aquí",
                        color = scheme.onSurfaceVariant,
                        fontSize = 20.sp
                    )
                },
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = scheme.onSurface,
                    fontSize = 20.sp,
                    lineHeight = 28.sp
                ),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = scheme.surface,
                    unfocusedContainerColor = scheme.surface,
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = scheme.outline,
                    cursorColor = scheme.primary
                )
            )

            OutlinedButton(
                onClick = {
                    if (text.isBlank()) {
                        status = "Escriba algo primero."
                    } else {
                        draft = parseVoiceText(text)
                        saveError = null
                        status = "Revíselo y guarde."
                    }
                },
                modifier = Modifier.height(58.dp),
                shape = RoundedCornerShape(15.dp),
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                AnimatedIcon("check", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(25.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Entender",
                    color = scheme.onSurface,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Surface(
                shape = RoundedCornerShape(15.dp),
                color = scheme.surfaceVariant,
                onClick = {
                    text = "Recuérdame tomar la pastilla a las 8 de la mañana"
                    draft = parseVoiceText(text)
                    status = "Revíselo y guarde."
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = "Usar ejemplo: Recuérdame tomar la pastilla a las 8 de la mañana"
                    }
            ) {
                Text(
                    text = "Ej.: Recuérdame tomar la pastilla a las 8",
                    color = scheme.onSurfaceVariant,
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }

            draft?.let { currentDraft ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.surface,
                    border = BorderStroke(2.dp, scheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryTile(
                                category = currentDraft.category,
                                sizeDp = 54,
                                iconDp = 31,
                                highContrast = highContrast
                            )
                            Spacer(modifier = Modifier.width(13.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentDraft.title,
                                    color = scheme.onSurface,
                                    fontSize = 22.sp,
                                    lineHeight = 29.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = buildString {
                                        append(ReminderTimeUtils.formatHumanDate(
                                            ReminderTimeUtils.toMillis(currentDraft.date, currentDraft.time)
                                        ))
                                        append(" · ")
                                        append(currentDraft.time.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale("es", "PE"))))
                                        if (currentDraft.estimated) append(" · hora estimada")
                                    },
                                    color = scheme.onSurfaceVariant,
                                    fontSize = 18.sp,
                                    lineHeight = 25.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DraftChip(text = currentDraft.category.nombre, container = scheme.surfaceVariant, content = scheme.onSurfaceVariant)
                            DraftChip(
                                text = if (currentDraft.isImportant) "Importante" else currentDraft.recurrence.etiqueta,
                                container = if (currentDraft.isImportant) scheme.errorContainer else scheme.surfaceVariant,
                                content = if (currentDraft.isImportant) scheme.onErrorContainer else scheme.onSurfaceVariant
                            )
                            if (currentDraft.estimated) {
                                DraftChip(
                                    text = "Revise la hora",
                                    container = scheme.errorContainer,
                                    content = scheme.onErrorContainer
                                )
                            }
                        }

                        if (currentDraft.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = currentDraft.description,
                                color = scheme.onSurfaceVariant,
                                fontSize = 19.sp,
                                lineHeight = 26.sp
                            )
                        }

                        if (saveError != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = saveError.orEmpty(),
                                color = scheme.error,
                                fontSize = 18.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    viewModel.create(
                                        title = currentDraft.title,
                                        description = currentDraft.description,
                                        category = currentDraft.category,
                                        date = currentDraft.date,
                                        time = currentDraft.time,
                                        recurrence = currentDraft.recurrence,
                                        isImportant = currentDraft.isImportant,
                                        isEnabled = true
                                    ) { result ->
                                        result.fold(
                                            onSuccess = {
                                                draft = null
                                                onSaved()
                                            },
                                            onFailure = {
                                                saveError = it.message ?: "No se pudo guardar."
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp),
                                shape = RoundedCornerShape(15.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.primary,
                                    contentColor = scheme.onPrimary
                                )
                            ) {
                                AnimatedIcon("check", contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Guardar", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    text = currentDraft.title
                                    draft = null
                                    status = "Edítelo y toque «Entender»."
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp),
                                shape = RoundedCornerShape(15.dp),
                                border = BorderStroke(1.dp, scheme.outlineVariant)
                            ) {
                                AnimatedIcon("edit", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(25.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Cambiar",
                                    color = scheme.onSurface,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "La voz la procesa su teléfono. También puede escribir.",
                color = scheme.onSurfaceVariant,
                fontSize = 18.sp,
                lineHeight = 25.sp
            )
        }
    }
}

@Composable
private fun DraftChip(
    text: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color
) {
    Surface(shape = RoundedCornerShape(999.dp), color = container) {
        Text(
            text = text,
            color = content,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
