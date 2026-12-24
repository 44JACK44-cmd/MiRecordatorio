package com.mirecordatorio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.mirecordatorio.app.ui.AppBackground
import com.mirecordatorio.app.ui.ReminderApp
import com.mirecordatorio.app.ui.ReminderViewModel
import com.mirecordatorio.app.ui.theme.MiRecordatorioTheme

/**
 * Única Activity principal (4 pestañas en Compose).
 * Aplica la apariencia elegida y el tamaño de letra de Ajustes.
 * La alarma a pantalla completa vive en `alarm/AlarmActivity.kt`.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: ReminderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings by viewModel.settings.collectAsState()
            val baseDensity = LocalDensity.current
            val wallpaperEnabled = settings.backgroundChoice != "solid" && settings.theme.name != "ALTO_CONTRASTE"
            MiRecordatorioTheme(mode = settings.theme, wallpaperEnabled = wallpaperEnabled) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = baseDensity.density,
                        fontScale = baseDensity.fontScale * settings.fontSize.factor
                    )
                ) {
                    AppBackground(settings = settings) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = Color.Transparent
                        ) {
                            ReminderApp(viewModel = viewModel, settings = settings)
                        }
                    }
                }
            }
        }
    }
}
