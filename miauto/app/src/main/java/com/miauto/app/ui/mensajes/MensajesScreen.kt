package com.miauto.app.ui.mensajes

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.miauto.app.data.modelo.AppMensajeria
import com.miauto.app.data.modelo.Mensaje
import com.miauto.app.data.modelo.Preferencias
import com.miauto.app.ui.componentes.Avatar
import com.miauto.app.ui.componentes.AvisoPermiso
import com.miauto.app.ui.componentes.Contador
import com.miauto.app.ui.componentes.Punto
import com.miauto.app.ui.componentes.color
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.ui.componentes.icono
import com.miauto.app.ui.componentes.rememberPermiso
import com.miauto.app.ui.theme.Naranja
import com.miauto.app.ui.theme.Superficie3
import com.miauto.app.util.Permisos
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Mensajes separados por app: WhatsApp, Teams, Correo, SMS y Telegram. */
@Composable
fun MensajesScreen() {
    val c = contenedor()
    val mensajes by c.mensajes.mensajes.collectAsStateWithLifecycle()
    val noVistos by c.mensajes.noVistos.collectAsStateWithLifecycle()
    val prefs by c.preferencias.preferencias.collectAsStateWithLifecycle(Preferencias())
    val permiso = rememberPermiso(Permisos::accesoNotificaciones)
    val context = LocalContext.current
    var pestana by rememberSaveable { mutableStateOf(AppMensajeria.WHATSAPP) }

    // Al salir de una pestaña, sus mensajes quedan como vistos (así los puntos se ven mientras la miras).
    DisposableEffect(pestana) {
        val actual = pestana
        onDispose { c.mensajes.marcarVistos(actual) }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f)) {
                Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppMensajeria.entries.forEach { app ->
                        val nuevos = mensajes.count { it.app == app && it.id in noVistos }
                        Pestana(app, seleccionada = app == pestana, nuevos = nuevos, onClick = { pestana = app }, modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            val leyendo = prefs.lecturaActiva
            Icon(
                if (leyendo) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = null,
                tint = if (leyendo) Naranja else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (leyendo) "Lectura automática" else "Lectura apagada",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!permiso) {
            AvisoPermiso(
                titulo = "Falta el acceso a notificaciones",
                explicacion = "MiAuto necesita leer las notificaciones para mostrarte los mensajes y leerlos en voz alta.",
                onActivar = { Permisos.abrirAccesoNotificaciones(context) },
            )
            return@Column
        }

        val lista = mensajes.filter { it.app == pestana }
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (lista.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No hay mensajes de ${pestana.nombre} todavía.\nCuando llegue uno aparecerá aquí y lo escucharás.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                    items(lista, key = { it.id }) { m ->
                        FilaMensaje(m, nuevo = m.id in noVistos, onEscuchar = { c.asistente.releer(m) })
                        if (m != lista.last()) HorizontalDivider(color = Color(0xFF23252A))
                    }
                }
            }
        }
    }
}

@Composable
private fun Pestana(app: AppMensajeria, seleccionada: Boolean, nuevos: Int, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = if (seleccionada) Superficie3 else Color.Transparent,
        contentColor = if (seleccionada) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.height(46.dp),
    ) {
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(app.icono(), contentDescription = null, tint = app.color(), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(app.nombre, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (nuevos > 0) {
                Spacer(Modifier.width(6.dp))
                Contador(nuevos, app.color())
            }
        }
    }
}

@Composable
private fun FilaMensaje(m: Mensaje, nuevo: Boolean, onEscuchar: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(m.remitente, tamano = 48.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            val titulo = buildString {
                append(m.remitente)
                m.conversacion?.let { append(" · $it") }
                m.origen?.let { append(" · $it") }
            }
            Text(titulo, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                m.texto,
                style = MaterialTheme.typography.bodyLarge,
                color = if (nuevo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(horaCorta(m.hora), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (nuevo) Punto()
        }
        Spacer(Modifier.width(10.dp))
        FilledTonalIconButton(
            onClick = onEscuchar,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Escuchar", modifier = Modifier.size(28.dp))
        }
    }
}

private val FormatoHora = SimpleDateFormat("HH:mm", Locale.forLanguageTag("es-CL"))

/** "18:41" si es de hoy; "Ayer" o la fecha si no. */
fun horaCorta(hora: Long): String {
    val hoy = Calendar.getInstance()
    val dia = Calendar.getInstance().apply { timeInMillis = hora }
    val mismoDia = hoy.get(Calendar.YEAR) == dia.get(Calendar.YEAR) && hoy.get(Calendar.DAY_OF_YEAR) == dia.get(Calendar.DAY_OF_YEAR)
    if (mismoDia) return FormatoHora.format(Date(hora))
    hoy.add(Calendar.DAY_OF_YEAR, -1)
    val ayer = hoy.get(Calendar.YEAR) == dia.get(Calendar.YEAR) && hoy.get(Calendar.DAY_OF_YEAR) == dia.get(Calendar.DAY_OF_YEAR)
    return if (ayer) "Ayer" else SimpleDateFormat("d MMM", Locale.forLanguageTag("es-CL")).format(Date(hora))
}
