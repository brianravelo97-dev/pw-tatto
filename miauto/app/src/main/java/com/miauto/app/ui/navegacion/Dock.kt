package com.miauto.app.ui.navegacion

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.miauto.app.services.voz.FaseAsistente
import com.miauto.app.ui.componentes.Contador
import com.miauto.app.ui.theme.Azul
import com.miauto.app.ui.theme.FondoDock
import com.miauto.app.ui.theme.Naranja
import com.miauto.app.ui.theme.Rojo
import com.miauto.app.ui.theme.SobreNaranja
import com.miauto.app.ui.theme.Superficie2
import com.miauto.app.ui.theme.Superficie3
import com.miauto.app.ui.theme.Texto2
import com.miauto.app.ui.theme.Texto3
import com.miauto.app.ui.theme.Verde
import com.miauto.app.util.Bateria
import com.miauto.app.util.Bluetooth
import com.miauto.app.util.EstadoBateria
import com.miauto.app.util.EstadoBluetooth
import com.miauto.app.util.Permisos
import com.miauto.app.util.Velocidad
import com.miauto.app.ui.componentes.rememberPermiso
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val FormatoHora = DateTimeFormatter.ofPattern("HH:mm")

private data class ElementoDock(val destino: Destino, val icono: ImageVector, val color: Color, val descripcion: String)

private val Elementos = listOf(
    ElementoDock(Destino.INICIO, Icons.Rounded.Apps, Superficie3, "Inicio"),
    ElementoDock(Destino.MAPAS, Icons.Rounded.Navigation, Verde, "Mapas"),
    ElementoDock(Destino.MUSICA, Icons.Rounded.MusicNote, Naranja, "Música"),
    ElementoDock(Destino.MENSAJES, Icons.Rounded.ChatBubble, Azul, "Mensajes"),
    ElementoDock(Destino.TELEFONO, Icons.Rounded.Call, Verde, "Teléfono"),
)

/** Barra lateral fija: hora y estado arriba, accesos al centro y micrófono abajo. */
@Composable
fun Dock(
    actual: Destino,
    mensajesNuevos: Int,
    faseAsistente: FaseAsistente,
    onSeleccion: (Destino) -> Unit,
    onMicrofono: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxHeight().width(96.dp).background(FondoDock).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Reloj()
        EstadoTelefono()
        Velocimetro()
        Spacer(Modifier.height(4.dp))
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Elementos.forEach { e ->
                val seleccionado = when (e.destino) {
                    Destino.INICIO -> actual == Destino.INICIO || actual == Destino.APPS || actual == Destino.AJUSTES
                    else -> actual == e.destino
                }
                TileDock(
                    e = e,
                    seleccionado = seleccionado,
                    contador = if (e.destino == Destino.MENSAJES) mensajesNuevos else 0,
                    onClick = {
                        // Tocar Inicio estando en Inicio abre la cuadrícula de apps (y viceversa).
                        val destino = if (e.destino == Destino.INICIO && actual == Destino.INICIO) Destino.APPS else e.destino
                        onSeleccion(destino)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        BotonMicrofono(faseAsistente, onMicrofono)
    }
}

@Composable
private fun Reloj() {
    val hora by produceState(LocalTime.now().format(FormatoHora)) {
        while (true) {
            value = LocalTime.now().format(FormatoHora)
            delay(1_000L - System.currentTimeMillis() % 1_000L)
        }
    }
    Text(hora, fontSize = 22.sp, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun EstadoTelefono() {
    val context = LocalContext.current
    val bateria by remember { Bateria.estado(context) }.collectAsStateWithLifecycle(EstadoBateria())
    val bt by remember { Bluetooth.estado(context) }.collectAsStateWithLifecycle(EstadoBluetooth())
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        if (bt.disponible) {
            Icon(
                when {
                    bt.conectado -> Icons.Rounded.BluetoothConnected
                    bt.activado -> Icons.Rounded.Bluetooth
                    else -> Icons.Rounded.BluetoothDisabled
                },
                contentDescription = if (bt.conectado) "Bluetooth conectado" else "Bluetooth",
                tint = if (bt.conectado) Naranja else Texto2,
                modifier = Modifier.size(15.dp),
            )
        }
        if (bateria.nivel >= 0) {
            Icon(
                when {
                    bateria.cargando -> Icons.Rounded.BatteryChargingFull
                    bateria.nivel <= 15 -> Icons.Rounded.BatteryAlert
                    else -> Icons.Rounded.BatteryStd
                },
                contentDescription = "Batería",
                tint = if (bateria.nivel <= 15 && !bateria.cargando) Rojo else Texto2,
                modifier = Modifier.size(15.dp),
            )
            Text("${bateria.nivel}%", fontSize = 12.sp, color = Texto2)
        }
    }
}

/** Velocidad actual según el GPS. Muestra «--» si no hay permiso de ubicación o GPS. */
@Composable
private fun Velocimetro() {
    val context = LocalContext.current
    val permiso = rememberPermiso(Permisos::ubicacion)
    val kmh by remember(permiso) { Velocidad.kmh(context) }.collectAsStateWithLifecycle(null)
    Column(
        Modifier.padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(Superficie2).padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            kmh?.toString() ?: "--",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = if ((kmh ?: 0) > LIMITE_AVISO_KMH) Rojo else MaterialTheme.colorScheme.onSurface,
            lineHeight = 26.sp,
        )
        Text("km/h", fontSize = 11.sp, color = Texto2, lineHeight = 12.sp)
    }
}

/** Sobre esta velocidad el número se pone rojo (velocidad máxima en autopistas de Chile). */
private const val LIMITE_AVISO_KMH = 120

@Composable
private fun TileDock(e: ElementoDock, seleccionado: Boolean, contador: Int, onClick: () -> Unit, modifier: Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (seleccionado) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .width(4.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Naranja),
            )
        }
        Box(
            Modifier
                .padding(vertical = 2.dp)
                .sizeIn(maxWidth = 56.dp, maxHeight = 56.dp)
                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(16.dp))
                .background(e.color)
                .clickable(role = Role.Tab, onClickLabel = e.descripcion, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(e.icono, contentDescription = e.descripcion, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        if (contador > 0) {
            Contador(contador, Rojo, Modifier.align(Alignment.TopCenter).offset(x = 22.dp))
        }
    }
}

@Composable
private fun BotonMicrofono(fase: FaseAsistente, onClick: () -> Unit) {
    val apagado = fase == FaseAsistente.APAGADO || fase == FaseAsistente.ERROR
    val escuchandoOrden = fase == FaseAsistente.ESCUCHANDO_ORDEN
    val pulso = rememberInfiniteTransition(label = "pulso")
    val escala by pulso.animateFloat(
        initialValue = 1f,
        targetValue = if (escuchandoOrden) 1.12f else 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "escala",
    )
    Box(
        Modifier
            .size(60.dp)
            .scale(escala)
            .clip(CircleShape)
            .background(if (apagado) Superficie2 else Naranja)
            .clickable(role = Role.Button, onClickLabel = "Hablar con Waton", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (apagado) Icons.Rounded.MicOff else Icons.Rounded.Mic,
            contentDescription = "Asistente de voz",
            tint = if (apagado) Texto3 else SobreNaranja,
            modifier = Modifier.size(32.dp),
        )
    }
}
