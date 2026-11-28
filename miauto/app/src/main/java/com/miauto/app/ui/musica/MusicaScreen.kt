package com.miauto.app.ui.musica

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miauto.app.ui.componentes.AvisoPermiso
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.ui.componentes.rememberPermiso
import com.miauto.app.util.AppsExternas
import com.miauto.app.util.Permisos

@Composable
fun MusicaScreen() {
    val c = contenedor()
    val vm: MusicaViewModel = viewModel { MusicaViewModel(c.media) }
    val estado by vm.estado.collectAsStateWithLifecycle()
    val permiso = rememberPermiso(Permisos::accesoNotificaciones)
    val context = LocalContext.current
    val avisos = LocalAvisos.current

    LaunchedEffect(permiso) { vm.actualizar() }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (!permiso || !estado.permiso) {
            AvisoPermiso(
                titulo = "Falta el acceso a notificaciones",
                explicacion = "Android solo deja ver y controlar la música de otras apps a quien tiene este acceso.",
                onActivar = { Permisos.abrirAccesoNotificaciones(context) },
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Caratula(estado.caratula, Modifier.fillMaxHeight().aspectRatio(1f))

            Column(Modifier.weight(1f)) {
                Text(
                    estado.app ?: "Música",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    estado.titulo ?: if (estado.activo) "Sin título" else "No hay música sonando",
                    style = MaterialTheme.typography.headlineLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    estado.artista ?: if (estado.activo) "" else "Abre una app de música para empezar",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = vm::anterior, enabled = estado.activo, modifier = Modifier.size(80.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", modifier = Modifier.size(44.dp))
                    }
                    FilledIconButton(onClick = vm::playPausa, enabled = estado.activo, modifier = Modifier.size(100.dp)) {
                        Icon(
                            if (estado.reproduciendo) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (estado.reproduciendo) "Pausar" else "Reproducir",
                            modifier = Modifier.size(56.dp),
                        )
                    }
                    FilledTonalIconButton(onClick = vm::siguiente, enabled = estado.activo, modifier = Modifier.size(80.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", modifier = Modifier.size(44.dp))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(
                        "Spotify" to AppsExternas.SPOTIFY,
                        "YouTube Music" to AppsExternas.YOUTUBE_MUSIC,
                        "YouTube" to AppsExternas.YOUTUBE,
                    ).forEach { (nombre, paquete) ->
                        AssistChip(
                            onClick = { avisos.resultado(context, AppsExternas.abrirApp(context, paquete), nombre, paquete) },
                            label = { Text(nombre, style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Caratula(caratula: Bitmap?, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(28.dp)
    if (caratula != null) {
        val imagen = remember(caratula) { caratula.asImageBitmap() }
        Image(imagen, contentDescription = "Carátula", contentScale = ContentScale.Crop, modifier = modifier.clip(forma))
    } else {
        Box(modifier.clip(forma).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(96.dp),
            )
        }
    }
}
