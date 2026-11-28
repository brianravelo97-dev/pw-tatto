package com.miauto.app.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.miauto.app.data.modelo.EstadoMusica
import com.miauto.app.data.modelo.Mensaje
import com.miauto.app.data.modelo.Navegador
import com.miauto.app.data.modelo.Preferencias
import com.miauto.app.ui.componentes.Avatar
import com.miauto.app.ui.componentes.AvisoPermiso
import com.miauto.app.ui.componentes.FilaGrande
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.componentes.Tarjeta
import com.miauto.app.ui.componentes.TituloTarjeta
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.ui.componentes.mostrarDireccion
import com.miauto.app.ui.componentes.rememberPermiso
import com.miauto.app.ui.mensajes.horaCorta
import com.miauto.app.ui.musica.BarraProgreso
import com.miauto.app.ui.musica.Caratula
import com.miauto.app.ui.musica.Controles
import com.miauto.app.ui.navegacion.Destino
import com.miauto.app.ui.theme.Azul
import com.miauto.app.ui.theme.Celeste
import com.miauto.app.ui.theme.Naranja
import com.miauto.app.ui.theme.Texto3
import com.miauto.app.ui.theme.Verde
import com.miauto.app.util.AppsExternas
import com.miauto.app.util.Permisos

/** Tablero: a dónde vamos, qué suena y el último mensaje. */
@Composable
fun InicioScreen(onIr: (Destino) -> Unit) {
    val c = contenedor()
    val musica by c.media.estado.collectAsStateWithLifecycle()
    val mensajes by c.mensajes.mensajes.collectAsStateWithLifecycle()
    val prefs by c.preferencias.preferencias.collectAsStateWithLifecycle(Preferencias())
    val notificaciones = rememberPermiso(Permisos::accesoNotificaciones)
    val microfono = rememberPermiso(Permisos::microfono)
    LaunchedEffect(notificaciones) { c.media.iniciar() }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (!notificaciones || !microfono) {
            AvisoPermiso(
                titulo = "Termina de configurar MiAuto",
                explicacion = when {
                    !notificaciones && !microfono -> "Faltan el acceso a notificaciones y el micrófono."
                    !notificaciones -> "Falta el acceso a notificaciones para la música y los mensajes."
                    else -> "Falta el micrófono para hablar con Waton."
                },
                textoBoton = "Ir a Ajustes",
                onActivar = { onIr(Destino.AJUSTES) },
            )
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Destinos(prefs, microfono, Modifier.weight(1.15f).fillMaxHeight())
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Reproductor(musica, onAbrir = { onIr(Destino.MUSICA) }, Modifier.weight(1f).fillMaxWidth())
                UltimoMensaje(mensajes.firstOrNull(), onClick = { onIr(Destino.MENSAJES) })
            }
        }
    }
}

@Composable
private fun Destinos(prefs: Preferencias, microfono: Boolean, modifier: Modifier) {
    val context = LocalContext.current
    val avisos = LocalAvisos.current
    val flecha: @Composable () -> Unit = {
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Texto3, modifier = Modifier.size(28.dp))
    }
    Tarjeta(modifier) {
        TituloTarjeta("¿A dónde vamos?", Icons.Rounded.NearMe, Verde)
        Spacer(Modifier.height(12.dp))
        FilaGrande(
            titulo = "Casa",
            icono = Icons.Rounded.Home,
            colorIcono = Verde,
            subtitulo = mostrarDireccion(prefs.direccionCasa, "Configúrala en Ajustes"),
            onClick = { avisos.navegarA(context, prefs.navegador, prefs.direccionCasa, "Casa") },
            final = flecha,
        )
        Spacer(Modifier.height(10.dp))
        FilaGrande(
            titulo = "Trabajo",
            icono = Icons.Rounded.Work,
            colorIcono = Azul,
            subtitulo = mostrarDireccion(prefs.direccionTrabajo, "Configúralo en Ajustes"),
            onClick = { avisos.navegarA(context, prefs.navegador, prefs.direccionTrabajo, "Trabajo") },
            final = flecha,
        )
        if (microfono) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = Naranja, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Di «Waton, llévame a casa»", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(Navegador.GOOGLE_MAPS to (Icons.Rounded.Map to Verde), Navegador.WAZE to (Icons.Rounded.Explore to Celeste))
                .forEach { (nav, estilo) ->
                    FilledTonalButton(
                        onClick = { avisos.resultado(context, AppsExternas.abrirApp(context, nav.paquete), nav.nombre, nav.paquete) },
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) {
                        Icon(estilo.first, contentDescription = null, tint = estilo.second, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(nav.nombre, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
        }
    }
}

@Composable
private fun Reproductor(musica: EstadoMusica, onAbrir: () -> Unit, modifier: Modifier) {
    val c = contenedor()
    Tarjeta(modifier, onClick = onAbrir) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compacto = maxHeight < 210.dp
            Column(Modifier.fillMaxSize()) {
                TituloTarjeta(if (musica.activo) musica.app ?: "Música" else "Música", Icons.Rounded.GraphicEq, Naranja)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Caratula(musica.caratula, Modifier.size(if (compacto) 56.dp else 72.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            musica.titulo ?: "Nada sonando",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            musica.artista ?: if (musica.activo) "" else "Toca para ir a Música",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (musica.activo) {
                    if (!compacto) {
                        Spacer(Modifier.height(12.dp))
                        BarraProgreso(musica)
                    }
                    Spacer(Modifier.weight(1f))
                    Controles(
                        reproduciendo = musica.reproduciendo,
                        onAnterior = c.media::anterior,
                        onPlayPausa = c.media::playPausa,
                        onSiguiente = c.media::siguiente,
                        grande = false,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            }
        }
    }
}

@Composable
private fun UltimoMensaje(m: Mensaje?, onClick: () -> Unit) {
    Tarjeta(Modifier.fillMaxWidth(), onClick = onClick, relleno = 14.dp) {
        if (m == null) {
            Text(
                "Sin mensajes nuevos",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(m.remitente, tamano = 44.dp, app = m.app)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row {
                        Text(m.remitente, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(horaCorta(m.hora), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(m.texto, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
