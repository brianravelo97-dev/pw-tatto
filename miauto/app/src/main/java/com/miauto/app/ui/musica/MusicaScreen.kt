package com.miauto.app.ui.musica

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.miauto.app.data.modelo.EstadoMusica
import com.miauto.app.ui.componentes.AvisoPermiso
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.componentes.TituloTarjeta
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.ui.componentes.rememberPermiso
import com.miauto.app.ui.theme.Naranja
import com.miauto.app.ui.theme.Superficie3
import com.miauto.app.ui.theme.Texto1
import com.miauto.app.util.AppsExternas
import com.miauto.app.util.Permisos
import kotlinx.coroutines.delay

@Composable
fun MusicaScreen() {
    val c = contenedor()
    val estado by c.media.estado.collectAsStateWithLifecycle()
    val permiso = rememberPermiso(Permisos::accesoNotificaciones)
    val context = LocalContext.current
    val avisos = LocalAvisos.current
    LaunchedEffect(permiso) { c.media.iniciar() }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!permiso || !estado.permiso) {
            AvisoPermiso(
                titulo = "Falta el acceso a notificaciones",
                explicacion = "Android solo deja ver y controlar la música de otras apps a quien tiene este acceso.",
                onActivar = { Permisos.abrirAccesoNotificaciones(context) },
            )
        }
        Row(
            Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Caratula(estado.caratula, Modifier.fillMaxHeight().aspectRatio(1f), redondeo = 22.dp)
            Column(Modifier.weight(1f)) {
                TituloTarjeta(
                    if (estado.activo) "Reproduciendo en ${estado.app ?: "tu reproductor"}" else "Música",
                    Icons.Rounded.GraphicEq,
                    Naranja,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    estado.titulo ?: if (estado.activo) "Sin título" else "No hay música sonando",
                    style = MaterialTheme.typography.headlineLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(estado.artista, estado.album).joinToString(" · ")
                        .ifBlank { if (estado.activo) "" else "Abre Spotify o YouTube Music, o di «Waton, pon música de…»" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (estado.activo) {
                    Spacer(Modifier.height(18.dp))
                    BarraProgreso(estado)
                    Spacer(Modifier.height(16.dp))
                    Controles(
                        reproduciendo = estado.reproduciendo,
                        onAnterior = c.media::anterior,
                        onPlayPausa = c.media::playPausa,
                        onSiguiente = c.media::siguiente,
                        grande = true,
                    )
                } else {
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf("Spotify" to AppsExternas.SPOTIFY, "YouTube Music" to AppsExternas.YOUTUBE_MUSIC).forEach { (nombre, paquete) ->
                            OutlinedButton(
                                onClick = { avisos.resultado(context, AppsExternas.abrirApp(context, paquete), nombre, paquete) },
                                modifier = Modifier.height(52.dp),
                            ) { Text("Abrir $nombre", style = MaterialTheme.typography.labelLarge) }
                        }
                    }
                }
            }
        }
    }
}

/** Botones anterior / play-pausa / siguiente. */
@Composable
fun Controles(
    reproduciendo: Boolean,
    onAnterior: () -> Unit,
    onPlayPausa: () -> Unit,
    onSiguiente: () -> Unit,
    grande: Boolean,
    modifier: Modifier = Modifier,
) {
    val lateral = if (grande) 68.dp else 52.dp
    val central = if (grande) 84.dp else 64.dp
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(if (grande) 24.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(
            onClick = onAnterior,
            modifier = Modifier.size(lateral),
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Superficie3),
        ) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", modifier = Modifier.size(lateral * 0.56f)) }
        FilledIconButton(
            onClick = onPlayPausa,
            modifier = Modifier.size(central),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Texto1, contentColor = MaterialTheme.colorScheme.background),
        ) {
            Icon(
                if (reproduciendo) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (reproduciendo) "Pausar" else "Reproducir",
                modifier = Modifier.size(central * 0.58f),
            )
        }
        FilledTonalIconButton(
            onClick = onSiguiente,
            modifier = Modifier.size(lateral),
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Superficie3),
        ) { Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", modifier = Modifier.size(lateral * 0.56f)) }
    }
}

/** Barra de progreso de la canción, actualizada dos veces por segundo mientras suena. */
@Composable
fun BarraProgreso(estado: EstadoMusica, mostrarTiempos: Boolean = true) {
    val posicion by produceState(posicionActual(estado), estado) {
        while (true) {
            value = posicionActual(estado)
            if (!estado.reproduciendo) break
            delay(500)
        }
    }
    val fraccion = if (estado.duracionMs > 0) (posicion.toFloat() / estado.duracionMs).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { fraccion },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
            color = Naranja,
            trackColor = Superficie3,
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
        )
        if (mostrarTiempos && estado.duracionMs > 0) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tiempo(posicion), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(tiempo(estado.duracionMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun posicionActual(e: EstadoMusica): Long {
    if (!e.reproduciendo) return e.posicionMs
    val transcurrido = ((SystemClock.elapsedRealtime() - e.actualizadoEn) * e.velocidad).toLong()
    return (e.posicionMs + transcurrido).coerceAtMost(if (e.duracionMs > 0) e.duracionMs else Long.MAX_VALUE)
}

private fun tiempo(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun Caratula(caratula: Bitmap?, modifier: Modifier = Modifier, redondeo: Dp = 14.dp) {
    val forma = RoundedCornerShape(redondeo)
    if (caratula != null) {
        val imagen = remember(caratula) { caratula.asImageBitmap() }
        Image(imagen, contentDescription = "Carátula", contentScale = ContentScale.Crop, modifier = modifier.clip(forma))
    } else {
        Box(modifier.clip(forma).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(56.dp))
        }
    }
}
