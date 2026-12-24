package com.mirecordatorio.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Apariencia elegible en Ajustes → Pantalla (como en el prototipo v4). */
enum class AppThemeMode {
    CLARO, OSCURO, ALTO_CONTRASTE;

    companion object {
        fun fromName(value: String?): AppThemeMode =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CLARO
    }
}

/** Claro premium: marfil + azul marino + dorado apagado. */
private val ClaroColors = lightColorScheme(
    primary = MiPrimary,
    onPrimary = MiOnPrimary,
    primaryContainer = MiPrimarySoft,
    onPrimaryContainer = MiOnPrimarySoft,
    secondary = MiGold,
    onSecondary = Color.White,
    background = MiBackground,
    onBackground = MiText,
    surface = MiCard,
    onSurface = MiText,
    surfaceVariant = MiSurfaceVariant,
    onSurfaceVariant = MiTextSecondary,
    outline = MiOutlineStrong,
    outlineVariant = MiBorder,
    error = MiError,
    onError = Color.White,
    errorContainer = MiErrorSoft,
    onErrorContainer = MiUrgentText
)

/** Oscuro premium: carbón azulado (nada de verde), dorado como acento. */
private val OscuroColors = darkColorScheme(
    primary = Color(0xFF86AEDD),
    onPrimary = Color(0xFF0D2138),
    primaryContainer = Color(0xFF26374E),
    onPrimaryContainer = Color(0xFFD9E7F7),
    secondary = Color(0xFFD3AC55),
    onSecondary = Color(0xFF2A1F05),
    background = Color(0xFF12151B),
    onBackground = Color(0xFFF3EFE6),
    surface = Color(0xFF1C2129),
    onSurface = Color(0xFFF3EFE6),
    surfaceVariant = Color(0xFF262D38),
    onSurfaceVariant = Color(0xFFBDB6A7),
    outline = Color(0xFF9A9484),
    outlineVariant = Color(0xFF3B424E),
    error = Color(0xFFFFB59A),
    onError = Color(0xFF3A1408),
    errorContainer = Color(0xFF3A241B),
    onErrorContainer = Color(0xFFFFD9C4)
)

/** Alto contraste estricto en blanco y negro (el color nunca es la única señal). */
private val AltoContrasteColors = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    primaryContainer = Color.White,
    onPrimaryContainer = Color.Black,
    secondary = Color.Black,
    onSecondary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color.White,
    onSurfaceVariant = Color.Black,
    outline = Color.Black,
    outlineVariant = Color.Black,
    error = Color.Black,
    onError = Color.White,
    errorContainer = Color.White,
    onErrorContainer = Color.Black
)

@Composable
fun MiRecordatorioTheme(
    mode: AppThemeMode = AppThemeMode.CLARO,
    wallpaperEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseScheme = when (mode) {
        AppThemeMode.CLARO -> ClaroColors
        AppThemeMode.OSCURO -> OscuroColors
        AppThemeMode.ALTO_CONTRASTE -> AltoContrasteColors
    }
    val displayScheme = if (wallpaperEnabled && mode != AppThemeMode.ALTO_CONTRASTE) {
        baseScheme.copy(
            background = Color.Transparent,
            surface = baseScheme.surface.copy(alpha = 0.94f),
            surfaceVariant = baseScheme.surfaceVariant.copy(alpha = 0.96f)
        )
    } else baseScheme
    MaterialTheme(
        colorScheme = displayScheme,
        typography = MiTypography,
        content = content
    )
}
