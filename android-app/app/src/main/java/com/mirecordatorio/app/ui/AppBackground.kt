package com.mirecordatorio.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.mirecordatorio.app.R
import com.mirecordatorio.app.data.AppSettings
import com.mirecordatorio.app.ui.theme.AppThemeMode
import com.mirecordatorio.app.ui.theme.MiBackground

private const val LAKE_WALLPAPER_URL =
    "https://upload.wikimedia.org/wikipedia/commons/thumb/5/5b/Mountain_lake_%28Unsplash%29.jpg/1280px-Mountain_lake_%28Unsplash%29.jpg"

/** Fondo fotográfico opcional. Los paneles y la veladura conservan contraste. */
@Composable
fun AppBackground(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val highContrast = settings.theme == AppThemeMode.ALTO_CONTRASTE
    val dark = settings.theme == AppThemeMode.OSCURO
    val showPhoto = !highContrast && settings.backgroundChoice != "solid"

    val baseColor = when {
        highContrast -> Color.White
        dark -> Color(0xFF12151B)
        else -> MiBackground
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        if (showPhoto) {
            val customUri = settings.customBackgroundUri.takeIf {
                settings.backgroundChoice == "custom" && it.isNotBlank()
            }
            AsyncImage(
                model = customUri ?: LAKE_WALLPAPER_URL,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.background_lake),
                error = painterResource(R.drawable.background_lake),
                modifier = Modifier.fillMaxSize()
            )
            // Velo marfil/carbón: permite reconocer la foto sin perder legibilidad.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (dark) Color(0xFF12151B).copy(alpha = 0.68f)
                        else MiBackground.copy(alpha = 0.70f)
                    )
            )
        }
        content()
    }
}
