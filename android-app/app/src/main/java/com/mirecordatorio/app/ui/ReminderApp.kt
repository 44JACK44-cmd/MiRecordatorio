package com.mirecordatorio.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirecordatorio.app.R
import com.mirecordatorio.app.data.AppSettings
import com.mirecordatorio.app.data.ReminderEntity
import com.mirecordatorio.app.ui.theme.AppThemeMode
import com.mirecordatorio.app.ui.theme.MiGoldGradient
import com.mirecordatorio.app.ui.theme.MiNavyDeep
import kotlinx.coroutines.delay

private enum class MainTab(val etiqueta: String, val iconRes: Int) {
    HOME("Inicio", R.drawable.ic_home),
    LIST("Lista", R.drawable.ic_list),
    NEW("Nuevo", R.drawable.ic_add),
    ASSISTANT("Asistente", R.drawable.ic_repeat),
    SETTINGS("Ajustes", R.drawable.ic_sliders)
}

/**
 * Raíz de la app: las 4 pestañas del prototipo v4 (Inicio, Lista, Nuevo,
 * Ajustes) con bienvenida la primera vez y hojas de voz/ayuda.
 * La alarma a pantalla completa es [com.mirecordatorio.app.alarm.AlarmActivity].
 */
@Composable
fun ReminderApp(
    viewModel: ReminderViewModel,
    settings: AppSettings
) {
    val reminders by viewModel.reminders.collectAsState()
    val allReminders by viewModel.allReminders.collectAsState()
    val history by viewModel.history.collectAsState()
    val dailyRecommendation by viewModel.dailyRecommendation.collectAsState()
    val highContrast = settings.theme == AppThemeMode.ALTO_CONTRASTE

    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var editing by remember { mutableStateOf<ReminderEntity?>(null) }
    var formKey by remember { mutableIntStateOf(0) }
    var listFilter by rememberSaveable { mutableStateOf(ListFilter.TODAY) }
    var sheetKind by remember { mutableStateOf<SheetKind?>(null) }
    var showVoice by remember { mutableStateOf(false) }
    var welcomeHandled by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowMillis = System.currentTimeMillis()
        }
    }

    // Bienvenida solo la primera vez (ajuste `onboarded` del prototipo).
    LaunchedEffect(settings.welcomeSeen, welcomeHandled) {
        if (!settings.welcomeSeen && !welcomeHandled && sheetKind == null && !showVoice) {
            sheetKind = SheetKind.WELCOME
        }
    }

    fun goNew() {
        editing = null
        formKey++
        tab = MainTab.NEW
    }

    fun goEdit(reminder: ReminderEntity) {
        editing = reminder
        formKey++
        tab = MainTab.NEW
    }

    // Cada pestaña empieza arriba, como en el prototipo.
    val scrollState = remember(tab, editing?.id) { ScrollState(0) }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            BottomBar(
                current = tab,
                onSelect = { selected ->
                    if (selected == MainTab.NEW) {
                        goNew()
                    } else {
                        tab = selected
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            when (tab) {
                MainTab.HOME -> HomeScreen(
                    reminders = reminders,
                    history = history,
                    settings = settings,
                    highContrast = highContrast,
                    nowMillis = nowMillis,
                    onVoice = { showVoice = true },
                    onCreate = { goNew() },
                    onSeeAll = {
                        listFilter = ListFilter.TODAY
                        tab = MainTab.LIST
                    },
                    onDone = { viewModel.complete(it) },
                    onSnooze = { viewModel.snooze(it) },
                    onEdit = { goEdit(it) }
                )

                MainTab.LIST -> ListScreen(
                    enabledReminders = reminders,
                    allReminders = allReminders,
                    history = history,
                    dailyRecommendation = dailyRecommendation,
                    settings = settings,
                    highContrast = highContrast,
                    nowMillis = nowMillis,
                    filter = listFilter,
                    onFilterChange = { listFilter = it },
                    onBack = { tab = MainTab.HOME },
                    onCreate = { goNew() },
                    onDone = { viewModel.complete(it) },
                    onSnooze = { viewModel.snooze(it) },
                    onActivate = { viewModel.setEnabled(it, true) },
                    onEdit = { goEdit(it) },
                    onDelete = { viewModel.delete(it) },
                    onUndo = { viewModel.undo(it) },
                    onEditHistory = { entry ->
                        viewModel.loadReminder(entry.reminderId) { entity ->
                            if (entity != null) goEdit(entity)
                        }
                    }
                )

                MainTab.NEW -> ReminderFormScreen(
                    viewModel = viewModel,
                    editing = editing,
                    formKey = formKey,
                    settings = settings,
                    highContrast = highContrast,
                    onBack = {
                        editing = null
                        tab = MainTab.LIST
                    },
                    onSaved = {
                        editing = null
                        listFilter = ListFilter.ALL
                        tab = MainTab.LIST
                    },
                    onVoice = { showVoice = true },
                    onDeleteEditing = { reminder ->
                        viewModel.delete(reminder)
                        editing = null
                        listFilter = ListFilter.ALL
                        tab = MainTab.LIST
                    }
                )

                MainTab.ASSISTANT -> AssistantScreen(
                    viewModel = viewModel,
                    onBack = { tab = MainTab.HOME },
                    onCreateReminder = { goNew() },
                    onOpenList = {
                        listFilter = ListFilter.PENDING
                        tab = MainTab.LIST
                    }
                )

                MainTab.SETTINGS -> SettingsScreen(
                    viewModel = viewModel,
                    settings = settings,
                    highContrast = highContrast,
                    onBack = { tab = MainTab.HOME },
                    onOpenSheet = { sheetKind = it }
                )
            }
        }
    }

    if (showVoice) {
        VoiceSheet(
            viewModel = viewModel,
            highContrast = highContrast,
            onDismiss = { showVoice = false },
            onSaved = {
                showVoice = false
                editing = null
                listFilter = ListFilter.ALL
                tab = MainTab.LIST
            }
        )
    }

    sheetKind?.let { kind ->
        SheetHost(
            kind = kind,
            onDismiss = {
                if (kind == SheetKind.WELCOME) {
                    viewModel.markWelcomeSeen()
                    welcomeHandled = true
                }
                sheetKind = null
            },
            onCreateReminder = {
                sheetKind = null
                if (kind == SheetKind.WELCOME) {
                    viewModel.markWelcomeSeen()
                    welcomeHandled = true
                }
                goNew()
            },
            onWelcomeDone = {
                viewModel.markWelcomeSeen()
                welcomeHandled = true
                sheetKind = null
            },
            onWelcomeGuide = {
                viewModel.markWelcomeSeen()
                welcomeHandled = true
                sheetKind = SheetKind.HELP
            }
        )
    }
}

@Composable
private fun BottomBar(
    current: MainTab,
    onSelect: (MainTab) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tabItem ->
                    if (tabItem == MainTab.NEW) {
                        // Botón central dorado (estilo foto de referencia)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .background(MiGoldGradient, CircleShape)
                                    .clickable { onSelect(tabItem) }
                                    .semantics { contentDescription = "Nuevo recordatorio" },
                                contentAlignment = Alignment.Center
                            ) {
                                AnimIconByRes(
                                    tabItem.iconRes,
                                    contentDescription = null,
                                    tint = MiNavyDeep,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tabItem.etiqueta,
                                color = scheme.onSurface,
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        val selected = current == tabItem
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(66.dp)
                                .semantics {
                                    contentDescription = tabItem.etiqueta
                                    this.selected = selected
                                },
                            shape = RoundedCornerShape(17.dp),
                            color = if (selected) scheme.primaryContainer else Color.Transparent,
                            onClick = { onSelect(tabItem) }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AnimIconByRes(tabItem.iconRes,
                                    contentDescription = null,
                                    tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(29.dp)
                                )
                                Text(
                                    text = tabItem.etiqueta,
                                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                    fontSize = 15.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(
                                            if (selected) scheme.secondary else Color.Transparent,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
