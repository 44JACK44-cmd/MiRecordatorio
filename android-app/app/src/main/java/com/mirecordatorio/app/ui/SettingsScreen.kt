package com.mirecordatorio.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mirecordatorio.app.R
import com.mirecordatorio.app.alarm.AlarmActivity
import com.mirecordatorio.app.alarm.AlarmScheduler
import com.mirecordatorio.app.alarm.NotificationHelper
import com.mirecordatorio.app.data.AppSettings
import com.mirecordatorio.app.data.FontSizeOption
import com.mirecordatorio.app.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Hojas que se abren desde Ajustes: una sola de ayuda (integra guía, preguntas, privacidad y acerca de) y la bienvenida. */
enum class SheetKind {
    HELP, WELCOME
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

private fun openExactAlarmSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        )
    }
}

/**
 * Ajustes del prototipo v4, funcionales en Android:
 * Avisos · Pantalla · Permisos y prueba · Datos · Ayuda.
 * La nota superior adapta el aviso web: aquí las alarmas sí son del sistema.
 */
@Composable
fun SettingsScreen(
    viewModel: ReminderViewModel,
    settings: AppSettings,
    highContrast: Boolean,
    onBack: () -> Unit,
    onOpenSheet: (SheetKind) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var exactGranted by remember {
        mutableStateOf(AlarmScheduler(context).canScheduleExactAlarms())
    }
    var feedback by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var selectDialog by remember { mutableStateOf<SelectKind?>(null) }
    var previewPlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }

    fun stopPreview() {
        try {
            previewPlayer?.stop()
        } catch (_: Exception) {
        }
        previewPlayer?.release()
        previewPlayer = null
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { previewPlayer?.release() } }
    }

    fun previewTone(tone: com.mirecordatorio.app.data.AlarmTone) {
        stopPreview()
        try {
            val player = android.media.MediaPlayer()
            player.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            context.resources.openRawResourceFd(tone.resId).use { fd ->
                player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            }
            player.setOnCompletionListener {
                runCatching { it.release() }
                if (previewPlayer === it) previewPlayer = null
            }
            player.prepare()
            player.start()
            previewPlayer = player
            feedback = "Sonando: ${tone.nombre}."
        } catch (_: Exception) {
            feedback = "No se pudo escuchar el tono en este teléfono."
        }
    }

    fun refreshPermissions() {
        notificationsGranted = hasNotificationPermission(context)
        exactGranted = AlarmScheduler(context).canScheduleExactAlarms()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notificationsGranted = granted
            feedback = if (granted) {
                "Permiso de notificaciones concedido."
            } else {
                "Sin permiso de avisos, la voz sonará pero no verá la notificación."
            }
        }

    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                viewModel.exportJson { json ->
                    scope.launch(Dispatchers.IO) {
                        val ok = runCatching {
                            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                                it.write(json)
                            }
                        }.isSuccess
                        withContext(Dispatchers.Main) {
                            feedback = if (ok) {
                                "Copia descargada. Guárdela en un lugar seguro."
                            } else {
                                "No se pudo guardar la copia."
                            }
                        }
                    }
                }
            }
        }

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch(Dispatchers.IO) {
                    val text = runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull().orEmpty()
                    withContext(Dispatchers.Main) {
                        if (text.isBlank()) {
                            feedback = "El archivo está vacío o no se pudo leer."
                        } else {
                            viewModel.importJson(text) { result ->
                                feedback = result.fold(
                                    onSuccess = { count -> "Se importaron $count recordatorios." },
                                    onFailure = { "Ese archivo no es una copia válida de Mi Recordatorio." }
                                )
                            }
                        }
                    }
                }
            }
        }

    val backgroundPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.updateSettings { it.copy(backgroundChoice = "custom", customBackgroundUri = uri.toString()) }
            feedback = "Foto guardada como fondo. Puede cambiarla cuando quiera."
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TopHeader(
            title = "Ajustes",
            subtitle = "A su manera",
            onBack = onBack
        )

        // Nota informativa (adaptada de la demo web a la app Android).
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                AnimatedIcon("info", contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Suena a la hora exacta, con la app cerrada.",
                    color = scheme.onPrimaryContainer,
                    fontSize = 18.sp,
                    lineHeight = 26.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ---------- Avisos ----------
        SectionTitle("Avisos")
        SettingsCard {
            ToggleRow(
                checked = settings.screenAlarm,
                onCheckedChange = { viewModel.updateSettings { s -> s.copy(screenAlarm = it) } },
                iconRes = R.drawable.ic_bell,
                iconTint = scheme.primary,
                title = "Aviso en pantalla",
                description = "Muestra la alarma a pantalla completa.",
                switchDescription = "Aviso en pantalla"
            )
            ToggleRow(
                checked = settings.sound,
                onCheckedChange = {
                    viewModel.updateSettings { s -> s.copy(sound = it) }
                    NotificationHelper.applyChannelSettings(context, sound = it, vibration = settings.vibration)
                },
                iconRes = R.drawable.ic_volume,
                iconTint = scheme.primary,
                title = "Sonido",
                description = "Suena un aviso suave a la hora.",
                switchDescription = "Sonido"
            )
            SelectSettingRow(
                label = "Tono de alarma",
                description = "Suena en bucle hasta que atiende el aviso.",
                valueText = com.mirecordatorio.app.data.AlarmTone.fromIndex(settings.alarmToneIndex).nombre,
                onClick = {
                    selectDialog = if (selectDialog == SelectKind.TONE) null else SelectKind.TONE
                }
            )
            if (selectDialog == SelectKind.TONE) {
                InlineOptions(
                    options = com.mirecordatorio.app.data.AlarmTone.entries.map { it.index to it.nombre },
                    current = settings.alarmToneIndex,
                    onPick = { value ->
                        viewModel.updateSettings { s -> s.copy(alarmToneIndex = value) }
                        selectDialog = null
                    }
                )
            }
            OutlinedButton(
                onClick = { previewTone(com.mirecordatorio.app.data.AlarmTone.fromIndex(settings.alarmToneIndex)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(bottom = 6.dp)
                    .semantics { contentDescription = "Escuchar el tono de alarma elegido" },
                shape = RoundedCornerShape(15.dp),
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                AnimatedIcon("bell", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Escuchar tono", color = scheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            }
            if (feedback != null && feedback!!.startsWith("Sonando")) {
                Text(
                    text = feedback.orEmpty(),
                    color = scheme.onSurfaceVariant,
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            ToggleRow(
                checked = settings.vibration,
                onCheckedChange = {
                    viewModel.updateSettings { s -> s.copy(vibration = it) }
                    NotificationHelper.applyChannelSettings(context, sound = settings.sound, vibration = it)
                },
                iconRes = R.drawable.ic_phone,
                iconTint = scheme.primary,
                title = "Vibración",
                description = "Solo en teléfonos compatibles.",
                switchDescription = "Vibración"
            )

            SelectSettingRow(
                label = "Avisar antes",
                description = "Un aviso previo, además de la alarma.",
                valueText = if (settings.preAlertMinutes == 0) "No avisar antes" else "${settings.preAlertMinutes} minutos antes",
                onClick = {
                    selectDialog = if (selectDialog == SelectKind.PRE_ALERT) null else SelectKind.PRE_ALERT
                }
            )
            if (selectDialog == SelectKind.PRE_ALERT) {
                InlineOptions(
                    options = listOf(
                        0 to "No avisar antes",
                        5 to "5 minutos antes",
                        10 to "10 minutos antes",
                        15 to "15 minutos antes"
                    ),
                    current = settings.preAlertMinutes,
                    onPick = { value ->
                        viewModel.updateSettings { s -> s.copy(preAlertMinutes = value) }
                        viewModel.rescheduleFuture()
                        selectDialog = null
                    }
                )
            }
            SelectSettingRow(
                label = "Posponer por",
                description = "Tiempo que espera al tocar «Posponer».",
                valueText = "${settings.snoozeMinutes} minutos",
                onClick = {
                    selectDialog = if (selectDialog == SelectKind.SNOOZE) null else SelectKind.SNOOZE
                }
            )
            if (selectDialog == SelectKind.SNOOZE) {
                InlineOptions(
                    options = listOf(
                        5 to "5 minutos",
                        10 to "10 minutos",
                        15 to "15 minutos",
                        30 to "30 minutos"
                    ),
                    current = settings.snoozeMinutes,
                    onPick = { value ->
                        viewModel.updateSettings { s -> s.copy(snoozeMinutes = value) }
                        viewModel.rescheduleFuture()
                        selectDialog = null
                    }
                )
            }

            ToggleRow(
                checked = settings.quietEnabled,
                onCheckedChange = { viewModel.updateSettings { s -> s.copy(quietEnabled = it) } },
                iconRes = R.drawable.ic_clock,
                iconTint = scheme.secondary,
                title = "No molestar",
                description = "Sin alarma en pantalla durante la noche. Los importantes sí se avisan.",
                switchDescription = "No molestar"
            )
            if (settings.quietEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TimeField(
                        label = "Desde",
                        hour = AppSettings.parseQuietTime(settings.quietFrom)?.hour ?: 22,
                        minute = AppSettings.parseQuietTime(settings.quietFrom)?.minute ?: 0,
                        onPicked = { h, m ->
                            viewModel.updateSettings { s -> s.copy(quietFrom = "%02d:%02d".format(h, m)) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TimeField(
                        label = "Hasta",
                        hour = AppSettings.parseQuietTime(settings.quietTo)?.hour ?: 7,
                        minute = AppSettings.parseQuietTime(settings.quietTo)?.minute ?: 0,
                        onPicked = { h, m ->
                            viewModel.updateSettings { s -> s.copy(quietTo = "%02d:%02d".format(h, m)) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // ---------- Pantalla ----------
        SectionTitle("Pantalla")
        SettingsCard {
            Text(
                text = "Tamaño de letra",
                color = scheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))
            SegmentedControl(
                options = FontSizeOption.entries.map { it.etiqueta },
                selectedIndex = FontSizeOption.entries.indexOf(settings.fontSize),
                onSelect = { index ->
                    viewModel.updateSettings { s -> s.copy(fontSize = FontSizeOption.entries[index]) }
                },
                contentDescription = "Tamaño de letra"
            )

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Apariencia",
                color = scheme.onSurface,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))
            ThemeGrid(
                selected = settings.theme,
                onSelect = { viewModel.updateSettings { s -> s.copy(theme = it) } }
            )

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Fondo",
                color = scheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Elija uno suave. La foto se atenúa para cuidar la lectura.",
                color = scheme.onSurfaceVariant,
                fontSize = 17.sp,
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackgroundChoiceButton(
                    label = "Marfil",
                    selected = settings.backgroundChoice == "solid",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.updateSettings { it.copy(backgroundChoice = "solid") } }
                )
                BackgroundChoiceButton(
                    label = "Lago en línea",
                    selected = settings.backgroundChoice == "lake",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.updateSettings { it.copy(backgroundChoice = "lake") } }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            BackgroundChoiceButton(
                label = if (settings.backgroundChoice == "custom") "Cambiar foto del teléfono" else "Elegir foto del teléfono",
                selected = settings.backgroundChoice == "custom",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    backgroundPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
            Text(
                text = "Foto: Aleksandra Boguslawska / Wikimedia Commons (CC0). Sin internet, se muestra la copia incluida en el teléfono. El modo de alto contraste oculta las fotos.",
                color = scheme.onSurfaceVariant,
                fontSize = 16.sp,
                lineHeight = 21.sp
            )
        }

        // ---------- Permisos y prueba ----------
        SectionTitle("Permisos y prueba")
        SettingsCard {
            Text(
                text = "Notificaciones del teléfono",
                color = scheme.onSurface,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when {
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> "Permitidas."
                    notificationsGranted -> "Permitidas."
                    else -> "Falta permitirlas."
                },
                color = scheme.onSurfaceVariant,
                fontSize = 18.sp,
                lineHeight = 25.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (notificationsGranted) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = scheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedIcon("check", contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            "Ya están permitidas",
                            color = scheme.onPrimaryContainer,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    )
                ) {
                    AnimatedIcon("bell", contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Permitir notificaciones", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Alarmas exactas",
                color = scheme.onSurface,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (exactGranted) {
                    "Permitidas."
                } else {
                    "Falta permitirlas."
                },
                color = scheme.onSurfaceVariant,
                fontSize = 18.sp,
                lineHeight = 25.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (exactGranted) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = scheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedIcon("check", contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            "Ya están permitidas",
                            color = scheme.onPrimaryContainer,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Button(
                    onClick = { openExactAlarmSettings(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    )
                ) {
                    AnimatedIcon("clock", contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Permitir alarmas exactas", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Voz en español",
                color = scheme.onSurface,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "La alarma le habla al sonar.",
                color = scheme.onSurfaceVariant,
                fontSize = 18.sp,
                lineHeight = 25.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        com.mirecordatorio.app.alarm.VoiceSupport.speakTest(context) { ok, detail ->
                            feedback = if (ok) {
                                "Se escuchó la prueba de voz ($detail)."
                            } else {
                                "No se escuchó voz: $detail. Toque «Instalar voz en español»."
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(62.dp)
                        .semantics { contentDescription = "Escuchar prueba de voz en español" },
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    )
                ) {
                    AnimatedIcon("mic", contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Escuchar prueba de voz", fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                }
                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(
                                Intent("android.intent.action.INSTALL_TTS_DATA")
                            )
                        } catch (_: Exception) {
                            feedback = "En su teléfono no hay pantalla para instalar voces. Busque «Texto a voz» en los ajustes del sistema."
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(62.dp)
                        .semantics { contentDescription = "Instalar voz en español" },
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, scheme.outlineVariant)
                ) {
                    Text(
                        "Instalar voz en español",
                        color = scheme.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2
                    )
                }
            }
            if (feedback != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = feedback.orEmpty(),
                    color = scheme.onSurfaceVariant,
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }

        ListLinkRow(
            iconRes = R.drawable.ic_bell,
            tileBg = Color(0xFFF5ECD7),
            tileInk = Color(0xFF9A7420),
            title = "Probar una alarma",
            subtitle = "Vea cómo se verá el aviso. No cambia sus datos.",
            onClick = {
                val intent = Intent(context, AlarmActivity::class.java).apply {
                    AlarmActivity.fillExtras(
                        intent = this,
                        reminderId = 0L,
                        title = "Prueba de alarma",
                        description = "Así se verá su recordatorio a la hora.",
                        categoryKey = "med",
                        isImportant = false,
                        occurrenceAtMillis = System.currentTimeMillis(),
                        isTest = true
                    )
                }
                context.startActivity(intent)
            },
            highContrast = highContrast
        )

        // ---------- Datos ----------
        SectionTitle("Datos")
        ListLinkRow(
            iconRes = R.drawable.ic_download,
            tileBg = Color(0xFFDCE9F3),
            tileInk = Color(0xFF1F4E6E),
            title = "Descargar copia",
            subtitle = "Guarde sus recordatorios en un archivo.",
            onClick = { exportLauncher.launch("mi-recordatorio-copia.json") },
            highContrast = highContrast
        )
        ListLinkRow(
            iconRes = R.drawable.ic_upload,
            tileBg = Color(0xFFF5ECD7),
            tileInk = Color(0xFF9A7420),
            title = "Importar copia",
            subtitle = "Recupere un archivo guardado.",
            onClick = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            highContrast = highContrast
        )
        ListLinkRow(
            iconRes = R.drawable.ic_delete,
            tileBg = scheme.errorContainer,
            tileInk = scheme.onErrorContainer,
            title = "Borrar todos mis datos",
            subtitle = "No se puede deshacer.",
            onClick = { showClearConfirm = true },
            highContrast = highContrast
        )
    if (showClearConfirm) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = scheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "¿Borrar todos los datos?",
                    color = scheme.onErrorContainer,
                    fontSize = 22.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Se borrarán todos sus recordatorios, el historial y los ajustes. No se puede deshacer. Si quiere conservar una copia, cancele y use «Descargar copia».",
                    color = scheme.onErrorContainer,
                    fontSize = 18.sp,
                    lineHeight = 26.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showClearConfirm = false
                            viewModel.deleteAll { feedback = "Todos los datos fueron borrados." }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.error,
                            contentColor = scheme.onError
                        )
                    ) {
                        Text("Sí, borrar todo", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showClearConfirm = false },
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp),
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(2.dp, scheme.primary)
                    ) {
                        Text("Cancelar", color = scheme.primary, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

        ListLinkRow(
            iconRes = R.drawable.ic_repeat,
            tileBg = scheme.surfaceVariant,
            tileInk = scheme.secondary,
            title = "Reiniciar datos de ejemplo",
            subtitle = "Vuelve a la demostración inicial.",
            onClick = {
                viewModel.resetDemo { feedback = "Datos de ejemplo restablecidos." }
            },
            highContrast = highContrast
        )

        if (feedback != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = scheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedIcon("check", contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = feedback.orEmpty(),
                        color = scheme.onPrimaryContainer,
                        fontSize = 19.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // ---------- Ayuda ----------
        SectionTitle("Ayuda")
        ListLinkRow(
            iconRes = R.drawable.ic_help,
            tileBg = Color(0xFFDCE9F3),
            tileInk = Color(0xFF1F4E6E),
            title = "Ayuda y preguntas",
            subtitle = "Guía rápida, sonidos, permisos, letra grande y más.",
            onClick = { onOpenSheet(SheetKind.HELP) },
            highContrast = highContrast
        )
        ListLinkRow(
            iconRes = R.drawable.ic_bell,
            tileBg = scheme.surfaceVariant,
            tileInk = scheme.onSurfaceVariant,
            title = "Ver introducción",
            subtitle = "La bienvenida de la primera vez.",
            onClick = { onOpenSheet(SheetKind.WELCOME) },
            highContrast = highContrast
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Mi Recordatorio · v1.0",
            color = scheme.onSurfaceVariant,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )
    }

    // ---------- Confirmar borrado total (en línea, sin ventana nueva) ----------
}


private enum class SelectKind { PRE_ALERT, SNOOZE, TONE }

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            content()
        }
    }
}

/** Opciones en línea (sin ventana nueva) para Avisar antes / Posponer por. */
@Composable
private fun InlineOptions(
    options: List<Pair<Int, String>>,
    current: Int,
    onPick: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            options.forEach { (value, label) ->
                val selected = current == value
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .semantics {
                            contentDescription = label
                            this.selected = selected
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onPick(value) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = scheme.primary,
                            unselectedColor = scheme.outline
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = scheme.onSurface,
                        fontSize = 19.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .padding(top = 15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectSettingRow(
    label: String,
    description: String,
    valueText: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.padding(vertical = 10.dp)) {
        Text(
            text = label,
            color = scheme.onSurface,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )
        @Suppress("UNUSED_EXPRESSION")
        description
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(15.dp),
            color = scheme.background,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "$label: $valueText. Toque para cambiar." }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = valueText,
                    color = scheme.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                DownChevron()
            }
        }
    }
}

@Composable
private fun BackgroundChoiceButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary
            )
        ) {
            Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(54.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, scheme.outlineVariant)
        ) {
            Text(label, color = scheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun ThemeGrid(
    selected: AppThemeMode,
    onSelect: (AppThemeMode) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ThemeOptionCard(
            label = "Claro",
            selected = selected == AppThemeMode.CLARO,
            onClick = { onSelect(AppThemeMode.CLARO) },
            swatch = {
                Box(
                    Modifier
                        .size(width = 44.dp, height = 30.dp)
                        .background(Color(0xFFFAF7F1), RoundedCornerShape(8.dp))
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .size(width = 22.dp, height = 30.dp)
                            .background(Color(0xFF1E3A5F), RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    )
                }
            },
            modifier = Modifier.weight(1f)
        )
        ThemeOptionCard(
            label = "Oscuro",
            selected = selected == AppThemeMode.OSCURO,
            onClick = { onSelect(AppThemeMode.OSCURO) },
            swatch = {
                Box(
                    Modifier
                        .size(width = 44.dp, height = 30.dp)
                        .background(Color(0xFF12151B), RoundedCornerShape(8.dp))
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .size(width = 22.dp, height = 30.dp)
                            .background(Color(0xFFD3AC55), RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    )
                }
            },
            modifier = Modifier.weight(1f)
        )
        ThemeOptionCard(
            label = "Contraste",
            selected = selected == AppThemeMode.ALTO_CONTRASTE,
            onClick = { onSelect(AppThemeMode.ALTO_CONTRASTE) },
            swatch = {
                Box(
                    Modifier
                        .size(width = 44.dp, height = 30.dp)
                        .background(Color.White, RoundedCornerShape(8.dp))
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .size(width = 22.dp, height = 30.dp)
                            .background(Color.Black, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    )
                }
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ThemeOptionCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    swatch: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .height(92.dp)
            .semantics {
                contentDescription = label
                this.selected = selected
                role = Role.RadioButton
            },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) scheme.primaryContainer else scheme.background,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else scheme.outlineVariant),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 30.dp)
                    .background(Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                swatch()
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                color = scheme.onSurface,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
