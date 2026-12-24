package com.mirecordatorio.app.ui

import android.graphics.PorterDuff
import android.graphics.drawable.AnimatedImageDrawable
import android.provider.Settings
import android.widget.ImageView
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.mirecordatorio.app.R

/**
 * Iconos ANIMADOS del prototipo v4 (WebP de Flaticon, recoloreados a azul
 * marino premium en `res/drawable-nodpi/ic_anim_<nombre>.webp`).
 *
 * - Si el sistema tiene las animaciones desactivadas (escala de animador a 0,
 *   opción de accesibilidad para reducir movimiento), se usa la versión
 *   estática (`_still.png`): mismo dibujo, sin movimiento.
 * - `tint` tiñe la silueta (SRC_IN = con alpha): sobre botones marinos esto
 *   reproduce el `filter: brightness(0) invert(1)` del prototipo y deja el
 *   icono blanco. Sin tint se ve el icono a todo color (negro + marino).
 */
@Composable
fun AnimatedIcon(
    name: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null
) {
    val context = LocalContext.current
    val reduceMotion = remember {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
    val resId = remember(name, reduceMotion) {
        val resName = if (reduceMotion) "ic_anim_${name}_still" else "ic_anim_$name"
        context.resources.getIdentifier(resName, "drawable", context.packageName)
    }

    if (resId == 0) {
        // Respaldo: vector del mismo icono si faltara el archivo animado.
        Icon(
            painter = painterResource(fallbackVector(name)),
            contentDescription = contentDescription,
            tint = if (tint == Color.Unspecified) LocalContentColor.current else tint,
            modifier = modifier
        )
        return
    }

    AndroidView(
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setImageResource(resId)
                applyTint(tint)
                tag = resId
                startAnimationIfNeeded()
            }
        },
        update = { imageView ->
            if (imageView.tag != resId) {
                imageView.setImageResource(resId)
                imageView.tag = resId
            }
            imageView.applyTint(tint)
            imageView.startAnimationIfNeeded()
        },
        modifier = modifier.then(
            if (contentDescription != null) {
                Modifier.semantics { this.contentDescription = contentDescription }
            } else {
                Modifier
            }
        )
    )
}

/** Variante para iconos elegidos por recurso (categorías, tiles de ajustes). */
@Composable
fun AnimIconByRes(
    resId: Int,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null
) {
    val animName = RES_TO_ANIM[resId]
    if (animName != null) {
        AnimatedIcon(
            name = animName,
            modifier = modifier,
            tint = tint,
            contentDescription = contentDescription
        )
    } else {
        Icon(
            painter = painterResource(resId),
            contentDescription = contentDescription,
            tint = if (tint == Color.Unspecified) LocalContentColor.current else tint,
            modifier = modifier
        )
    }
}

private fun ImageView.applyTint(tint: Color) {
    if (tint == Color.Unspecified) {
        clearColorFilter()
    } else {
        setColorFilter(tint.toArgb(), PorterDuff.Mode.SRC_IN)
    }
}

private fun ImageView.startAnimationIfNeeded() {
    // AnimatedImageDrawable es API 28+; en API 26–27 el WebP se ve estático.
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P) return
    (drawable as? AnimatedImageDrawable)?.let { animated ->
        animated.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
        if (!animated.isRunning) animated.start()
    }
}

private fun fallbackVector(name: String): Int = when (name) {
    "bell" -> R.drawable.ic_bell
    "check" -> R.drawable.ic_check
    "clock" -> R.drawable.ic_clock
    "mic", "mic_live" -> R.drawable.ic_mic
    "home" -> R.drawable.ic_home
    "list" -> R.drawable.ic_list
    "plus" -> R.drawable.ic_add
    "sliders" -> R.drawable.ic_sliders
    "trash" -> R.drawable.ic_delete
    "edit" -> R.drawable.ic_edit
    "search" -> R.drawable.ic_search
    "cal" -> R.drawable.ic_calendar
    "alert" -> R.drawable.ic_alert
    "undo" -> R.drawable.ic_undo
    "copy" -> R.drawable.ic_copy
    "download" -> R.drawable.ic_download
    "upload" -> R.drawable.ic_upload
    "shield" -> R.drawable.ic_shield
    "info" -> R.drawable.ic_info
    "help" -> R.drawable.ic_help
    "sparkles" -> R.drawable.ic_repeat
    "chevron" -> R.drawable.ic_chevron_right
    "arrow_left" -> R.drawable.ic_arrow_left
    "x" -> R.drawable.ic_close
    "phone" -> R.drawable.ic_phone
    "pill" -> R.drawable.ic_pill
    "drop" -> R.drawable.ic_drop
    "food" -> R.drawable.ic_food
    "walk" -> R.drawable.ic_walk
    "sun" -> R.drawable.ic_sliders
    else -> R.drawable.ic_bell
}

private val RES_TO_ANIM: Map<Int, String> = mapOf(
    R.drawable.ic_bell to "bell",
    R.drawable.ic_check to "check",
    R.drawable.ic_clock to "clock",
    R.drawable.ic_mic to "mic",
    R.drawable.ic_home to "home",
    R.drawable.ic_list to "list",
    R.drawable.ic_add to "plus",
    R.drawable.ic_sliders to "sliders",
    R.drawable.ic_delete to "trash",
    R.drawable.ic_edit to "edit",
    R.drawable.ic_search to "search",
    R.drawable.ic_calendar to "cal",
    R.drawable.ic_alert to "alert",
    R.drawable.ic_undo to "undo",
    R.drawable.ic_copy to "copy",
    R.drawable.ic_download to "download",
    R.drawable.ic_upload to "upload",
    R.drawable.ic_shield to "shield",
    R.drawable.ic_info to "info",
    R.drawable.ic_help to "help",
    R.drawable.ic_repeat to "sparkles",
    R.drawable.ic_chevron_right to "chevron",
    R.drawable.ic_arrow_left to "arrow_left",
    R.drawable.ic_close to "x",
    R.drawable.ic_phone to "phone",
    R.drawable.ic_pill to "pill",
    R.drawable.ic_drop to "drop",
    R.drawable.ic_food to "food",
    R.drawable.ic_walk to "walk"
)
