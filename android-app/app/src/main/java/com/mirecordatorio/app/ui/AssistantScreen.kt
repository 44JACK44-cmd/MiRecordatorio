package com.mirecordatorio.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirecordatorio.app.R
import com.mirecordatorio.app.data.AssistantState
import com.mirecordatorio.app.ui.theme.MiGoldGradient
import com.mirecordatorio.app.ui.theme.MiGoldPale
import com.mirecordatorio.app.ui.theme.MiNavyDeep
import com.mirecordatorio.app.ui.theme.MiPrimaryGradient
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class Exercise { NONE, MEMORY, CALC, ATTENTION }

private data class DailyTask(val id: String, val title: String, val iconName: String)

private val DAILY_TASKS = listOf(
    DailyTask("agua", "Beber un vaso de agua", "drop"),
    DailyTask("caminar", "Caminar 10 minutos", "walk"),
    DailyTask("fruta", "Comer una fruta", "food"),
    DailyTask("llamar", "Llamar a un familiar", "phone"),
    DailyTask("leer", "Leer 5 minutos", "list"),
    DailyTask("sol", "Tomar sol 5 minutos", "sun")
)

/**
 * Asistente diario: sugiere con datos del propio teléfono (sin nube ni IA
 * externa), ofrece ejercicios mentales jugables y tareas breves, y suma XP
 * para subir de nivel (Nivel 1 Principiante → Nivel 7 Maestro del día a día).
 * Completar recordatorios («Ya lo hice») también suma XP.
 */
@Composable
fun AssistantScreen(
    viewModel: ReminderViewModel,
    onBack: () -> Unit,
    onCreateReminder: () -> Unit,
    onOpenList: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val state by viewModel.assistantState.collectAsState()
    val recommendation by viewModel.dailyRecommendation.collectAsState()
    val reminders by viewModel.reminders.collectAsState()

    LaunchedEffect(Unit) { viewModel.refreshRecommendation() }
    var exercise by remember { mutableStateOf(Exercise.NONE) }

    var previousLevel by remember { mutableIntStateOf(state.level) }
    var levelUpBanner by remember { mutableStateOf(false) }
    LaunchedEffect(state.level) {
        if (state.level > previousLevel) {
            levelUpBanner = true
            previousLevel = state.level
            delay(5000)
            levelUpBanner = false
        } else {
            previousLevel = state.level
        }
    }

    val pendingCount = reminders.count { it.isEnabled }
    val suggestion = when {
        pendingCount > 0 -> "Tiene $pendingCount recordatorios pendientes. M\u00e1rquelos como hechos y sume 10 XP."
        state.checkedTasksToday.size < DAILY_TASKS.size -> "Hoy puede sumar XP con una tarea breve de abajo."
        else -> "Buen día: un ejercicio corto mantiene la mente activa."
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopHeader(
            title = "Asistente",
            subtitle = "",
            onBack = onBack
        )

        // ---------- Nivel y progreso (estilo objetivo diario) ----------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MiPrimaryGradient, RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.photo_senior),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NIVEL ${state.level}",
                            color = MiGoldPale,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = state.levelTitle,
                            color = Color.White,
                            fontSize = 27.sp,
                            lineHeight = 33.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (state.nextThreshold != null) {
                                "${state.xp} XP · faltan ${state.xpToNext} para el nivel ${state.level + 1}"
                            } else {
                                "${state.xp} XP · ¡Nivel máximo!"
                            },
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 18.sp,
                            lineHeight = 24.sp
                        )
                    }
                }

                // Barra de progreso tipo objetivo diario
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(7.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = state.progressToNext)
                            .height(14.dp)
                            .background(MiGoldGradient, RoundedCornerShape(7.dp))
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LevelStat(value = state.checkedTasksToday.size.toString(), label = "Tareas hoy", modifier = Modifier.weight(1f))
                    LevelStat(value = state.tasksDoneTotal.toString(), label = "Tareas", modifier = Modifier.weight(1f))
                    LevelStat(value = state.exercisesDone.toString(), label = "Ejercicios", modifier = Modifier.weight(1f))
                }
            }
        }

        if (levelUpBanner) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MiGoldPale,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedIcon("sparkles", contentDescription = null, tint = MiNavyDeep, modifier = Modifier.size(30.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "¡Subió al Nivel ${state.level}: ${state.levelTitle}!",
                        color = MiNavyDeep,
                        fontSize = 20.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // ---------- Sugerencia del asistente ----------
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    AnimatedIcon("sparkles", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = suggestion,
                        color = scheme.onSurface,
                        fontSize = 20.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onCreateReminder,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary
                        )
                    ) {
                        AnimatedIcon("plus", contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(7.dp))
                        Text("Crear recordatorio", fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenList,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        AnimatedIcon("list", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            "Ver mi día",
                            color = scheme.onSurface,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // ---------- Recomendación oficial con respaldo offline ----------
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedIcon("sparkles", contentDescription = null, tint = scheme.secondary, modifier = Modifier.size(27.dp))
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = recommendation.title,
                        color = scheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (recommendation.fromInternet) scheme.primaryContainer else scheme.surfaceVariant
                    ) {
                        Text(
                            text = if (recommendation.fromInternet) "En línea" else "Guardada",
                            color = if (recommendation.fromInternet) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Text(
                    text = recommendation.text,
                    color = scheme.onSurface,
                    fontSize = 18.sp,
                    lineHeight = 24.sp
                )
                Text(
                    text = "Fuente: ${recommendation.sourceName}. Es orientación general, no sustituye una indicación profesional.",
                    color = scheme.onSurfaceVariant,
                    fontSize = 16.sp,
                    lineHeight = 21.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(recommendation.sourceUrl)))
                            }
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        Text("Ver fuente", color = scheme.primary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { viewModel.refreshRecommendation(force = true) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        Text("Actualizar", color = scheme.primary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // ---------- Ejercicios mentales ----------
        SectionTitle("Ejercicios mentales")
        if (exercise == Exercise.NONE) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExerciseCard(
                    title = "Memoria",
                    iconName = "sparkles",
                    tint = scheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { exercise = Exercise.MEMORY }
                )
                ExerciseCard(
                    title = "Cálculo",
                    iconName = "plus",
                    tint = scheme.secondary,
                    modifier = Modifier.weight(1f),
                    onClick = { exercise = Exercise.CALC }
                )
                ExerciseCard(
                    title = "Atención",
                    iconName = "search",
                    tint = scheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { exercise = Exercise.ATTENTION }
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when (exercise) {
                                Exercise.MEMORY -> "Memoria"
                                Exercise.CALC -> "Cálculo"
                                Exercise.ATTENTION -> "Atención"
                                Exercise.NONE -> ""
                            },
                            color = scheme.onSurface,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { exercise = Exercise.NONE }, modifier = Modifier.height(52.dp)) {
                            Text("Volver", color = scheme.primary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    when (exercise) {
                        Exercise.MEMORY -> MemoryExercise(onFinish = { correct -> viewModel.awardExercise(correct) })
                        Exercise.CALC -> CalcExercise(onFinish = { correct -> viewModel.awardExercise(correct) })
                        Exercise.ATTENTION -> AttentionExercise(onFinish = { correct -> viewModel.awardExercise(correct) })
                        Exercise.NONE -> Unit
                    }
                }
            }
        }

        // ---------- Tareas de hoy ----------
        SectionTitle("Tareas de hoy")
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                DAILY_TASKS.forEachIndexed { index, task ->
                    if (index > 0) {
                        HorizontalDivider(color = scheme.outlineVariant)
                    }
                    AssistantTaskRow(
                        task = task,
                        checked = task.id in state.checkedTasksToday,
                        onCheckedChange = { checked -> viewModel.setAssistantTaskChecked(task.id, checked) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun LevelStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 18.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ExerciseCard(
    title: String,
    iconName: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .height(118.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Ejercicio de $title. Gana 20 XP si acierta." },
        shape = RoundedCornerShape(20.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedIcon(iconName, contentDescription = null, tint = tint, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                color = scheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = "+20 XP",
                color = scheme.secondary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AssistantTaskRow(
    task: DailyTask,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedIcon(task.iconName, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(30.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = task.title,
            color = if (checked) scheme.onSurfaceVariant else scheme.onSurface,
            fontSize = 20.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = scheme.primary,
                checkmarkColor = scheme.onPrimary,
                uncheckedColor = scheme.outline
            ),
            modifier = Modifier
                .size(52.dp)
                .semantics { contentDescription = "Marcar tarea: ${task.title}" }
        )
    }
}

@Composable
private fun ExerciseFeedback(correct: Boolean, detail: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (correct) scheme.primaryContainer else scheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedIcon(
                if (correct) "check" else "alert",
                contentDescription = null,
                tint = if (correct) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = detail,
                color = if (correct) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                fontSize = 19.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MemoryExercise(onFinish: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val pool = remember { listOf("Agua", "Sol", "Libro", "Flor", "Gato", "Pan", "Luna", "Mesa") }
    var round by remember { mutableIntStateOf(0) }
    var phase by remember(round) { mutableIntStateOf(0) } // 0 ver, 1 elegir, 2 resultado
    val sequence = remember(round) { pool.shuffled(Random).take(3) }
    val options = remember(round) {
        (sequence + pool.filter { it !in sequence }.shuffled(Random).take(3)).shuffled(Random)
    }
    var picked by remember(round) { mutableStateOf<Set<String>>(emptySet()) }
    var awarded by remember(round) { mutableStateOf(false) }

    LaunchedEffect(round, phase) {
        if (phase == 0) {
            delay(4000)
            phase = 1
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (phase == 0) {
            Text(
                text = "Memorice estas tres palabras:",
                color = scheme.onSurfaceVariant,
                fontSize = 19.sp,
                lineHeight = 26.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sequence.forEach { word ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = word,
                            color = scheme.onPrimaryContainer,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 16.dp, horizontal = 6.dp),
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = "Se ocultan en unos segundos…",
                color = scheme.onSurfaceVariant,
                fontSize = 18.sp
            )
        } else {
            Text(
                text = if (phase == 1) "¿Cuáles vio? Toque 3." else "Resultado:",
                color = scheme.onSurfaceVariant,
                fontSize = 19.sp,
                lineHeight = 26.sp
            )
            options.chunked(2).forEach { rowWords ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowWords.forEach { word ->
                        val selected = word in picked
                        val isCorrectWord = word in sequence
                        val bg = when {
                            phase == 2 && isCorrectWord -> scheme.primaryContainer
                            phase == 2 && selected && !isCorrectWord -> scheme.errorContainer
                            selected -> scheme.primary
                            else -> scheme.surfaceVariant
                        }
                        val fg = when {
                            phase == 2 && isCorrectWord -> scheme.onPrimaryContainer
                            phase == 2 && selected && !isCorrectWord -> scheme.onErrorContainer
                            selected -> scheme.onPrimary
                            else -> scheme.onSurface
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .clickable(enabled = phase == 1) {
                                    picked = if (selected) picked - word else picked + word
                                }
                                .semantics { contentDescription = "Palabra $word" },
                            shape = RoundedCornerShape(14.dp),
                            color = bg
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(60.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = word,
                                    color = fg,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            if (phase == 1) {
                Button(
                    onClick = {
                        val correct = picked == sequence.toSet()
                        if (!awarded) {
                            onFinish(correct)
                            awarded = true
                        }
                        phase = 2
                    },
                    enabled = picked.size == 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    )
                ) {
                    Text("Comprobar", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                val correct = picked == sequence.toSet()
                ExerciseFeedback(
                    correct = correct,
                    detail = if (correct) {
                        "¡Muy bien! Vio las tres. +20 XP"
                    } else {
                        "Eran: ${sequence.joinToString(", ")}. +5 XP por participar."
                    }
                )
                OutlinedButton(
                    onClick = { round++ },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, scheme.outlineVariant)
                ) {
                    Text("Otra vez", color = scheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun CalcExercise(onFinish: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var round by remember { mutableIntStateOf(0) }
    val a = remember(round) { Random.nextInt(12, 90) }
    val b = remember(round) { Random.nextInt(7, 49) }
    val correct = a + b
    val options = remember(round) {
        listOf(correct, correct + 1, correct - 2, correct + 10).distinct().shuffled(Random)
    }
    var picked by remember(round) { mutableStateOf<Int?>(null) }
    var awarded by remember(round) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "¿Cuánto es $a + $b?",
            color = scheme.onSurface,
            fontSize = 28.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.fillMaxWidth()
        )
        options.chunked(2).forEach { rowValues ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowValues.forEach { value ->
                    val isPicked = picked == value
                    val isCorrect = value == correct
                    val bg = when {
                        picked != null && isCorrect -> scheme.primaryContainer
                        isPicked -> scheme.errorContainer
                        else -> scheme.surfaceVariant
                    }
                    val fg = when {
                        picked != null && isCorrect -> scheme.onPrimaryContainer
                        isPicked -> scheme.onErrorContainer
                        else -> scheme.onSurface
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clickable(enabled = picked == null) {
                                picked = value
                                if (!awarded) {
                                    onFinish(value == correct)
                                    awarded = true
                                }
                            }
                            .semantics { contentDescription = "Respuesta $value" },
                        shape = RoundedCornerShape(14.dp),
                        color = bg
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = value.toString(), color = fg, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        if (picked != null) {
            ExerciseFeedback(
                correct = picked == correct,
                detail = if (picked == correct) {
                    "¡Correcto! $a + $b = $correct. +20 XP"
                } else {
                    "Era $correct. +5 XP por participar."
                }
            )
            OutlinedButton(
                onClick = { round++ },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Text("Siguiente", color = scheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AttentionExercise(onFinish: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var round by remember { mutableIntStateOf(0) }
    val targetPos = remember(round) { Random.nextInt(16) }
    val oddValue = remember(round) { if (Random.nextBoolean()) 8 else 9 }
    var picked by remember(round) { mutableStateOf<Int?>(null) }
    var awarded by remember(round) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Toque el número diferente:",
            color = scheme.onSurfaceVariant,
            fontSize = 19.sp,
            lineHeight = 26.sp
        )
        (0 until 16).chunked(4).forEach { rowIndices ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowIndices.forEach { index ->
                    val value = if (index == targetPos) oddValue else 6
                    val isTarget = index == targetPos
                    val isPicked = picked == index
                    val bg = when {
                        picked != null && isTarget -> scheme.primaryContainer
                        isPicked -> scheme.errorContainer
                        else -> scheme.surfaceVariant
                    }
                    val fg = when {
                        picked != null && isTarget -> scheme.onPrimaryContainer
                        isPicked -> scheme.onErrorContainer
                        else -> scheme.onSurface
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clickable(enabled = picked == null) {
                                picked = index
                                if (!awarded) {
                                    onFinish(index == targetPos)
                                    awarded = true
                                }
                            }
                            .semantics { contentDescription = "Número $value" },
                        shape = RoundedCornerShape(14.dp),
                        color = bg
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = value.toString(), color = fg, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        if (picked != null) {
            ExerciseFeedback(
                correct = picked == targetPos,
                detail = if (picked == targetPos) {
                    "¡Lo vio! Era el $oddValue. +20 XP"
                } else {
                    "El diferente era el $oddValue. +5 XP por participar."
                }
            )
            OutlinedButton(
                onClick = { round++ },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Text("Siguiente", color = scheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

