package com.mirecordatorio.app.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirecordatorio.app.R

/**
 * Hojas de ayuda del prototipo v4 (guía, preguntas, privacidad, acerca de)
 * más la bienvenida de la primera vez. Todas son desplazables y grandes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetHost(
    kind: SheetKind,
    onDismiss: () -> Unit,
    onCreateReminder: () -> Unit,
    onWelcomeDone: () -> Unit,
    onWelcomeGuide: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            when (kind) {
                // Una sola hoja de ayuda: guía + preguntas + privacidad + acerca de.
                SheetKind.HELP -> HelpContent(onCreateReminder) { onDismiss() }
                SheetKind.WELCOME -> WelcomeContent(onWelcomeDone, onWelcomeGuide)
            }
        }
    }
}

@Composable
private fun SheetHeader(title: String, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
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
            onClick = onClose,
            modifier = Modifier.semantics { contentDescription = "Cerrar" }
        ) {
            IconButton(onClick = onClose, modifier = Modifier.size(54.dp)) {
                AnimatedIcon("x", contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun GuideStep(number: Int, title: String, description: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(scheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number.toString(),
                    color = scheme.onPrimaryContainer,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = scheme.onSurface,
                    fontSize = 22.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    color = scheme.onSurfaceVariant,
                    fontSize = 19.sp,
                    lineHeight = 27.sp
                )
            }
        }
    }
}

@Composable
private fun HelpContent(onCreateReminder: () -> Unit, onDismiss: () -> Unit) {
    SheetHeader("Ayuda y preguntas", onDismiss)

    ProseHeading("Guía rápida: tres pasos")
    GuideStep(1, "Crear", "Escríbalo o dígalo con Voz.")
    GuideStep(2, "Cuándo", "Una vez, diario o lunes a viernes.")
    GuideStep(3, "Aviso", "Pantalla grande a la hora exacta.")
    InfoNote(
        text = "Si no suena: revise permisos y volumen."
    )

    ProseHeading("Preguntas frecuentes")
    FaqItem(
        iconRes = R.drawable.ic_help,
        question = "¿Cómo creo un recordatorio?",
        answers = listOf(
            "Nuevo → escriba, elija tipo y hora → Guardar. O dígalo con Voz."
        ),
        initiallyExpanded = true
    )
    FaqItem(
        iconRes = R.drawable.ic_bell,
        question = "¿Por qué no suena mi recordatorio?",
        answers = listOf(
            "Revise hora, volumen y permisos en Ajustes."
        )
    )
    FaqItem(
        iconRes = R.drawable.ic_alert,
        question = "¿Qué significa «importante»?",
        answers = listOf(
            "Suena pantalla completa incluso de noche. Para medicinas y citas."
        )
    )
    FaqItem(
        iconRes = R.drawable.ic_sliders,
        question = "¿Cómo agrando la letra?",
        answers = listOf(
            "Ajustes → Tamaño de letra."
        )
    )
    FaqItem(
        iconRes = R.drawable.ic_mic,
        question = "¿La voz funciona siempre?",
        answers = listOf(
            "Necesita voz en español instalada. Si no, escriba el recordatorio."
        )
    )
    FaqItem(
        iconRes = R.drawable.ic_shield,
        question = "¿Dónde están mis datos?",
        answers = listOf(
            "Solo en su teléfono. Copia y borrado en Ajustes → Datos."
        )
    )

    ProseHeading("Privacidad")
    ProseText("Todo se guarda en su teléfono. La voz puede procesarla su teléfono; si prefiere, escriba.")
    ProseText("Sin datos de salud, sin terceros, sin publicidad.")
    InfoNote(
        iconRes = R.drawable.ic_shield,
        text = "No reemplaza a su médico. En emergencia, llame al 911."
    )

    ProseHeading("Acerca de")
    ProseText("Mi Recordatorio v1.0. Avisos simples, a la hora exacta.")
    ProseText("Para que nadie olvide lo importante.")

    BigPrimaryButton(
        text = "Crear recordatorio",
        iconRes = R.drawable.ic_add,
        onClick = onCreateReminder
    )
}

@Composable
private fun FaqItem(
    iconRes: Int,
    question: String,
    answers: List<String>,
    initiallyExpanded: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember(question) { mutableStateOf(initiallyExpanded) }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "$question. ${if (expanded) "Plegar" else "Desplegar"}" },
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimIconByRes(iconRes,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(29.dp)
                )
                Spacer(modifier = Modifier.width(11.dp))
                Text(
                    text = question,
                    color = scheme.onSurface,
                    fontSize = 20.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                androidx.compose.material3.IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(52.dp)
                ) {
                    AnimatedIcon("chevron", contentDescription = if (expanded) "Plegar respuesta" else "Ver respuesta", tint = scheme.onSurfaceVariant, modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer { rotationZ = if (expanded) 90f else 0f })
                }
            }
            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                answers.forEach { answer ->
                    Text(
                        text = answer,
                        color = scheme.onSurfaceVariant,
                        fontSize = 19.sp,
                        lineHeight = 28.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeContent(onWelcomeDone: () -> Unit, onWelcomeGuide: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .background(scheme.primaryContainer, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            AnimatedIcon("bell", contentDescription = null, tint = scheme.primary, modifier = Modifier.size(46.dp))
        }
        Text(
            text = "Bienvenido a Mi Recordatorio",
            color = scheme.onSurface,
            fontSize = 28.sp,
            lineHeight = 35.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Sus recordatorios, a tiempo y sin complicaciones.",
            color = scheme.onSurfaceVariant,
            fontSize = 20.sp,
            lineHeight = 28.sp
        )
    }

    WelcomeItem(
        iconRes = R.drawable.ic_mic,
        tileColor = scheme.primaryContainer,
        tint = scheme.onPrimaryContainer,
        title = "Cree con voz o botones grandes",
        description = "Diga «Recuérdame…» o escríbalo."
    )
    WelcomeItem(
        iconRes = R.drawable.ic_bell,
        tileColor = scheme.surfaceVariant,
        tint = scheme.secondary,
        title = "Avisos claros a la hora",
        description = "Pantalla grande a la hora exacta."
    )
    WelcomeItem(
        iconRes = R.drawable.ic_sliders,
        tileColor = ColorGoldSoft,
        tint = ColorGoldInk,
        title = "A su manera",
        description = "Letra grande. Tema claro, oscuro o contraste."
    )

    BigPrimaryButton(text = "Comenzar", onClick = onWelcomeDone)
    OutlinedButton(
        onClick = onWelcomeGuide,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Text("Ver guía rápida", color = scheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
    }
}

private val ColorGoldSoft = androidx.compose.ui.graphics.Color(0xFFF5ECD7)
private val ColorGoldInk = androidx.compose.ui.graphics.Color(0xFF9A7420)

@Composable
private fun WelcomeItem(
    iconRes: Int,
    tileColor: androidx.compose.ui.graphics.Color,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    description: String
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(tileColor, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                AnimIconByRes(iconRes,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(31.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = scheme.onSurface,
                    fontSize = 20.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    color = scheme.onSurfaceVariant,
                    fontSize = 18.sp,
                    lineHeight = 25.sp
                )
            }
        }
    }
}

@Composable
private fun ProseHeading(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 22.sp,
        lineHeight = 29.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .semantics { heading() }
    )
}

@Composable
private fun ProseText(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 19.sp,
        lineHeight = 28.sp,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun InfoNote(text: String, iconRes: Int = R.drawable.ic_info) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            AnimIconByRes(iconRes,
                contentDescription = null,
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(11.dp))
            Text(
                text = text,
                color = scheme.onPrimaryContainer,
                fontSize = 18.sp,
                lineHeight = 26.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
