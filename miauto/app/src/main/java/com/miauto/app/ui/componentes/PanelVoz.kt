package com.miauto.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miauto.app.services.voz.EstadoAsistente
import com.miauto.app.services.voz.FaseAsistente
import com.miauto.app.ui.theme.Naranja
import kotlin.math.sin

private val Sugerencias = listOf("Siguiente canción", "Pon música de…", "Llama a Mamá", "Llévame a casa", "Lee mis mensajes")

/** Panel inferior «Te escucho…» mientras el asistente escucha o responde. */
@Composable
fun PanelVoz(estado: EstadoAsistente, onCerrar: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = estado.panelVisible,
        enter = fadeIn() + slideInVertically { it / 3 },
        exit = fadeOut() + slideOutVertically { it / 3 },
        modifier = modifier,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xB8080809))
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onCerrar),
            contentAlignment = Alignment.BottomCenter,
        ) {
            run {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp,
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                ) {
                    Row(Modifier.padding(horizontal = 24.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Ondas(activo = estado.fase == FaseAsistente.ESCUCHANDO_ORDEN, nivel = estado.nivel)
                        Spacer(Modifier.width(22.dp))
                        Column(Modifier.weight(1f)) {
                            val escuchando = estado.fase == FaseAsistente.ESCUCHANDO_ORDEN
                            Text(
                                if (escuchando) "Te escucho…" else estado.transcripcion.ifBlank { "Waton" }.let { "«$it»" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (escuchando) estado.transcripcion.ifBlank { "Dime qué necesitas" } else estado.respuesta,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (escuchando) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Sugerencias.take(4).forEach { Sugerencia(it) }
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        FilledTonalIconButton(onClick = onCerrar, modifier = Modifier.size(56.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cerrar", modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Sugerencia(texto: String) {
    Surface(shape = RoundedCornerShape(20.dp), color = Color.Transparent, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
        Text(
            texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}

/** Barras animadas; su altura sigue el volumen del micrófono. */
@Composable
private fun Ondas(activo: Boolean, nivel: Float) {
    val transicion = rememberInfiniteTransition(label = "ondas")
    val fase by transicion.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1_200), RepeatMode.Restart),
        label = "fase",
    )
    Canvas(Modifier.size(width = 110.dp, height = 56.dp)) {
        val barras = 10
        val ancho = size.width / (barras * 1.7f)
        val separacion = (size.width - ancho * barras) / (barras - 1)
        val intensidad = if (activo) 0.35f + nivel * 0.65f else 0.25f
        repeat(barras) { i ->
            val onda = (sin(fase + i * 0.7f) + 1f) / 2f
            val alto = size.height * (0.2f + 0.8f * onda * intensidad)
            drawRoundRect(
                color = Naranja,
                topLeft = Offset(i * (ancho + separacion), (size.height - alto) / 2f),
                size = Size(ancho, alto),
                cornerRadius = CornerRadius(ancho / 2f),
            )
        }
    }
}
