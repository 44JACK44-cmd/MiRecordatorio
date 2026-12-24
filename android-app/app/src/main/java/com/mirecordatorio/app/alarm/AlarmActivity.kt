package com.mirecordatorio.app.alarm

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.mirecordatorio.app.R
import com.mirecordatorio.app.core.ReminderTimeUtils
import com.mirecordatorio.app.data.ReminderCategory
import com.mirecordatorio.app.data.ReminderManager
import com.mirecordatorio.app.data.SettingsRepository
import com.mirecordatorio.app.ui.AnimatedIcon
import com.mirecordatorio.app.ui.theme.MiGoldBright
import com.mirecordatorio.app.ui.theme.MiPrimaryGradient
import com.mirecordatorio.app.ui.theme.MiRecordatorioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pantalla grande de alarma del prototipo v4 (antes: `alarmView()`).
 *
 * Se abre por `fullScreenIntent` cuando suena con el teléfono bloqueado
 * (si el fabricante no concede ese permiso, queda la notificación con voz).
 * Botones grandes: «Ya lo hice», «Posponer» y «No podré hacerlo» con
 * confirmación, igual que en el prototipo. El modo prueba cierra sin tocar datos.
 */
class AlarmActivity : ComponentActivity() {

    private var reminderId: Long = -1L
    private var isTest: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
            .ifBlank { getString(R.string.notification_fallback) }
        val description = intent.getStringExtra(EXTRA_DESCRIPTION).orEmpty()
        val categoryKey = intent.getStringExtra(EXTRA_CATEGORY_KEY) ?: "other"
        val phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER).orEmpty()
        val isImportant = intent.getBooleanExtra(EXTRA_IS_IMPORTANT, false)
        val occurrenceAt = intent.getLongExtra(
            EXTRA_OCCURRENCE_AT,
            System.currentTimeMillis()
        )
        val settings = SettingsRepository(this).loadOnce()

        setContent {
            MiRecordatorioTheme(mode = settings.theme) {
                AlarmScreen(
                    reminderId = reminderId,
                    title = title,
                    description = description,
                    category = ReminderCategory.fromKey(categoryKey),
                    isImportant = isImportant,
                    occurrenceAtMillis = occurrenceAt,
                    isTest = isTest,
                    snoozeMinutes = settings.snoozeMinutes,
                    highContrast = settings.theme.name == "ALTO_CONTRASTE",
                    animationsOff = animatorScaleOff(),
                    onDone = { runAction { ReminderManager(this@AlarmActivity).complete(reminderId) } },
                    onSnooze = { runAction { ReminderManager(this@AlarmActivity).snooze(reminderId) } },
                    onSkip = { runAction { ReminderManager(this@AlarmActivity).skip(reminderId) } },
                    onClose = {
                        ReminderSpeechService.stop(this@AlarmActivity)
                        finish()
                    }
                )
            }
        }
    }

    private fun animatorScaleOff(): Boolean = try {
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    } catch (_: Exception) {
        false
    }

    private fun runAction(block: suspend () -> Unit) {
        if (isTest) {
            finish()
            return
        }
        ReminderSpeechService.stop(this)
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { block() }
            withContext(Dispatchers.Main) { finish() }
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "alarm_reminder_id"
        const val EXTRA_TITLE = "alarm_title"
        const val EXTRA_DESCRIPTION = "alarm_description"
        const val EXTRA_PHONE_NUMBER = "alarm_phone_number"
        const val EXTRA_CATEGORY_KEY = "alarm_category"
        const val EXTRA_IS_IMPORTANT = "alarm_important"
        const val EXTRA_OCCURRENCE_AT = "alarm_occurrence_at"
        const val EXTRA_IS_TEST = "alarm_is_test"

        fun fillExtras(
            intent: Intent,
            reminderId: Long,
            title: String,
            description: String,
            phoneNumber: String = "",
            categoryKey: String,
            isImportant: Boolean,
            occurrenceAtMillis: Long,
            isTest: Boolean
        ) {
            intent.putExtra(EXTRA_REMINDER_ID, reminderId)
            intent.putExtra(EXTRA_TITLE, title)
            intent.putExtra(EXTRA_DESCRIPTION, description)
            intent.putExtra(EXTRA_PHONE_NUMBER, phoneNumber)
            intent.putExtra(EXTRA_CATEGORY_KEY, categoryKey)
            intent.putExtra(EXTRA_IS_IMPORTANT, isImportant)
            intent.putExtra(EXTRA_OCCURRENCE_AT, occurrenceAtMillis)
            intent.putExtra(EXTRA_IS_TEST, isTest)
        }
    }
}

@Composable
private fun AlarmScreen(
    reminderId: Long,
    title: String,
    description: String,
    category: ReminderCategory,
    isImportant: Boolean,
    occurrenceAtMillis: Long,
    isTest: Boolean,
    snoozeMinutes: Int,
    highContrast: Boolean,
    animationsOff: Boolean,
    onDone: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit,
    onClose: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var confirmSkip by remember { mutableStateOf(false) }

    val timeText = remember(occurrenceAtMillis) {
        ReminderTimeUtils.toLocalDateTime(occurrenceAtMillis)
            .format(DateTimeFormatter.ofPattern("h:mm", Locale("es", "PE")))
    }
    val amPm = remember(occurrenceAtMillis) {
        ReminderTimeUtils.toLocalDateTime(occurrenceAtMillis)
            .format(DateTimeFormatter.ofPattern("a", Locale("es", "PE")))
            .lowercase(Locale("es", "PE"))
    }

    val pulse = rememberInfiniteTransition(label = "alarmPulse")
    val bellScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (animationsOff) 1f else 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bellScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (highContrast) Modifier.background(scheme.background)
                else Modifier.background(MiPrimaryGradient)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Panel central tipo prototipo
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = scheme.surface,
                border = BorderStroke(if (highContrast) 2.dp else 1.dp, scheme.outlineVariant),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(118.dp)
                            .graphicsLayer {
                                scaleX = bellScale
                                scaleY = bellScale
                            }
                            .background(
                                if (highContrast) scheme.primaryContainer.copy(alpha = 0.15f)
                                else MiGoldBright.copy(alpha = 0.35f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .background(scheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedIcon("bell", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(58.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = when {
                            isTest -> "PRUEBA DE ALARMA"
                            isImportant -> "RECORDATORIO IMPORTANTE"
                            else -> "ES HORA DE"
                        },
                        color = if (isImportant && !isTest) scheme.error else scheme.secondary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.semantics { heading() }
                    )

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeText,
                            color = scheme.onSurface,
                            fontSize = 62.sp,
                            lineHeight = 68.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.semantics {
                                contentDescription = "Son las $timeText $amPm"
                            }
                        )
                        Text(
                            text = " $amPm",
                            color = scheme.onSurfaceVariant,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    Text(
                        text = title,
                        color = scheme.onSurface,
                        fontSize = 28.sp,
                        lineHeight = 37.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Recordatorio: $title" }
                    )

                    Text(
                        text = description.ifBlank { "Es hora de su recordatorio." },
                        color = scheme.onSurfaceVariant,
                        fontSize = 20.sp,
                        lineHeight = 28.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlarmChip(text = category.nombre)
                        if (isImportant && !isTest) {
                            AlarmChip(
                                text = "Importante",
                                container = scheme.errorContainer,
                                content = scheme.onErrorContainer
                            )
                        }
                        if (isTest) {
                            AlarmChip(
                                text = "No cambia sus datos",
                                container = scheme.surfaceVariant,
                                content = scheme.secondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onDone,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .semantics {
                                contentDescription = if (isTest) "Cerrar prueba" else "Ya lo hice: $title"
                            },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary
                        )
                    ) {
                        AnimatedIcon("check", contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isTest) "Cerrar prueba" else "Ya lo hice",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!isTest) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onSnooze,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(66.dp)
                                .semantics { contentDescription = "Posponer $title por $snoozeMinutes minutos" },
                            shape = RoundedCornerShape(17.dp),
                            border = BorderStroke(1.dp, scheme.outlineVariant)
                        ) {
                            AnimatedIcon("clock", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(29.dp))
                            Spacer(modifier = Modifier.width(9.dp))
                            Text(
                                "Posponer $snoozeMinutes minutos",
                                color = scheme.onSurface,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (!confirmSkip) {
                            OutlinedButton(
                                onClick = { confirmSkip = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .semantics { contentDescription = "No podré hacerlo hoy: $title" },
                                shape = RoundedCornerShape(15.dp),
                                border = BorderStroke(1.dp, scheme.outlineVariant)
                            ) {
                                Text(
                                    "No podré hacerlo",
                                    color = scheme.onSurface,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = scheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "¿Omitirlo por hoy?",
                                        color = scheme.onErrorContainer,
                                        fontSize = 19.sp,
                                        lineHeight = 26.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = onSkip,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(60.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = scheme.error,
                                                contentColor = scheme.onError
                                            )
                                        ) {
                                            Text("Sí, omitir", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { confirmSkip = false },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(60.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(2.dp, scheme.primary)
                                        ) {
                                            Text(
                                                "Volver",
                                                color = scheme.primary,
                                                fontSize = 19.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        androidx.compose.material3.TextButton(
                            onClick = onClose,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .semantics { contentDescription = "Cerrar y dejar pendiente: $title" }
                        ) {
                            Text(
                                "Cerrar y dejar pendiente",
                                color = scheme.onSurfaceVariant,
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

@Composable
private fun AlarmChip(
    text: String,
    container: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceVariant,
    content: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(shape = RoundedCornerShape(999.dp), color = container) {
        Text(
            text = text,
            color = content,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

