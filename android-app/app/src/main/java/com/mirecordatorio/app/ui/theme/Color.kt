package com.mirecordatorio.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Paleta PREMIUM para Mi Recordatorio (reemplaza al verde oscuro del prototipo).
 *
 * Dirección: papel marfil + azul marino profundo + dorado apagado + terracota.
 * El verde oscuro ya no es el color primario: queda solo un toque oliva
 * apagado en la categoría Movimiento. Cada color tiene un trabajo:
 *
 * - Fondo marfil cálido: baja el deslumbramiento frente al blanco puro.
 * - Tarjetas blancas con borde visible: el recordatorio se separa del fondo.
 * - Azul marino: acciones, iconos, pestaña activa y confirmación.
 * - Dorado apagado: acento secundario (etiquetas, realces), nunca texto largo.
 * - Carbón (no negro puro): texto principal.
 * - Terracota: solo urgente/atrasado, siempre acompañado de icono y texto.
 */
val MiBackground = Color(0xFFFAF7F1)
val MiCard = Color(0xFFFFFFFF)
val MiBorder = Color(0xFFE2DCD0)

val MiPrimary = Color(0xFF1E3A5F)
val MiOnPrimary = Color(0xFFFFFFFF)
val MiPrimarySoft = Color(0xFFE3EAF3)
val MiOnPrimarySoft = Color(0xFF17304F)

val MiGold = Color(0xFF9A7420)
val MiGoldSoft = Color(0xFFF5ECD7)

val MiText = Color(0xFF1B1E24)
val MiTextSecondary = Color(0xFF5C574E)
val MiSurfaceVariant = Color(0xFFF2EEE6)

val MiUrgent = Color(0xFFC24A21)
val MiUrgentSoft = Color(0xFFFBEFE7)
val MiUrgentText = Color(0xFF8F3212)

val MiOutlineStrong = Color(0xFF7A7466)
val MiError = Color(0xFFB3261E)
val MiErrorSoft = Color(0xFFFBEAE8)

// Degradados premium para hero y alarma (solo en tema claro; en alto contraste se ignoran)
val MiNavyDeep = Color(0xFF14263A)
val MiNavyLight = Color(0xFF2E5A8F)
val MiGoldBright = Color(0xFFC9A44C)
val MiGoldPale = Color(0xFFE8D9B0)
val MiPrimaryGradient = Brush.linearGradient(listOf(MiNavyDeep, MiPrimary, MiNavyLight))
val MiGoldGradient = Brush.linearGradient(listOf(MiGoldBright, MiGold))
