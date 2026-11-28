package com.miauto.app.ui.mensajes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miauto.app.data.modelo.AppMensajeria
import com.miauto.app.data.modelo.Mensaje
import com.miauto.app.services.EstadoVoz
import com.miauto.app.ui.componentes.AvisoPermiso
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.ui.componentes.rememberPermiso
import com.miauto.app.ui.theme.ColorSms
import com.miauto.app.ui.theme.ColorTelegram
import com.miauto.app.ui.theme.ColorWhatsApp
import com.miauto.app.util.Permisos
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MensajesScreen() {
    val c = contenedor()
    val vm: MensajesViewModel = viewModel { MensajesViewModel(c.mensajes, c.preferencias, c.lectorVoz) }
    val mensajes by vm.mensajes.collectAsStateWithLifecycle()
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val voz by vm.estadoVoz.collectAsStateWithLifecycle()
    val permiso = rememberPermiso(Permisos::accesoNotificaciones)
    val context = LocalContext.current

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Leer mensajes en voz alta", style = MaterialTheme.typography.titleLarge)
                    Text(
                        textoEstadoLectura(prefs.lecturaActiva, prefs.appsLeidas, voz),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = prefs.lecturaActiva, onCheckedChange = vm::cambiarLectura, modifier = Modifier.scale(1.3f))
                Spacer(Modifier.width(24.dp))
                FilledTonalIconButton(onClick = vm::limpiar, enabled = mensajes.isNotEmpty(), modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Borrar lista")
                }
            }
        }

        when {
            !permiso -> AvisoPermiso(
                titulo = "Falta el acceso a notificaciones",
                explicacion = "MiAuto necesita leer las notificaciones de WhatsApp, Telegram y SMS para mostrarte los mensajes y leerlos en voz alta.",
                onActivar = { Permisos.abrirAccesoNotificaciones(context) },
            )
            mensajes.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Aún no hay mensajes.\nCuando llegue uno aparecerá aquí.",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(mensajes, key = { it.id }) { mensaje ->
                    TarjetaMensaje(mensaje, onClick = { vm.releer(mensaje) })
                }
            }
        }
    }
}

private fun textoEstadoLectura(activa: Boolean, apps: Set<AppMensajeria>, voz: EstadoVoz): String = when {
    voz == EstadoVoz.SIN_IDIOMA -> "Falta la voz en español: instálala en Ajustes del teléfono > Texto a voz."
    voz == EstadoVoz.ERROR -> "El motor de voz del teléfono no está disponible."
    !activa -> "Desactivado"
    apps.isEmpty() -> "No hay apps elegidas (cámbialo en Ajustes)"
    else -> "Activado para " + AppMensajeria.entries.filter { it in apps }.joinToString(", ") { it.nombre }
}

fun colorApp(app: AppMensajeria): Color = when (app) {
    AppMensajeria.WHATSAPP -> ColorWhatsApp
    AppMensajeria.TELEGRAM -> ColorTelegram
    AppMensajeria.SMS -> ColorSms
}

private val FormatoHora = SimpleDateFormat("HH:mm", Locale.forLanguageTag("es-CL"))

@Composable
fun TarjetaMensaje(mensaje: Mensaje, onClick: () -> Unit, modifier: Modifier = Modifier, lineas: Int = 2) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).background(colorApp(mensaje.app).copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(mensaje.app.nombre.take(1), style = MaterialTheme.typography.titleLarge, color = colorApp(mensaje.app))
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        mensaje.remitente + (mensaje.conversacion?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "${mensaje.app.nombre} · ${FormatoHora.format(Date(mensaje.hora))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(mensaje.texto, style = MaterialTheme.typography.bodyLarge, maxLines = lineas, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                Icons.Rounded.RecordVoiceOver,
                contentDescription = "Volver a leer",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
