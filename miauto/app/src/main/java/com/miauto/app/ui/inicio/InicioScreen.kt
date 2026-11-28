package com.miauto.app.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miauto.app.Contenedor
import com.miauto.app.data.modelo.EstadoMusica
import com.miauto.app.data.modelo.Mensaje
import com.miauto.app.data.modelo.Preferencias
import com.miauto.app.ui.componentes.AvisoPermiso
import com.miauto.app.ui.componentes.BotonGrande
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.ui.componentes.rememberPermiso
import com.miauto.app.ui.mensajes.TarjetaMensaje
import com.miauto.app.ui.musica.Caratula
import com.miauto.app.ui.navegacion.Destino
import com.miauto.app.util.Permisos
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class InicioViewModel(private val c: Contenedor) : ViewModel() {
    val musica: StateFlow<EstadoMusica> = c.media.estado
    val mensajes: StateFlow<List<Mensaje>> = c.mensajes.mensajes
    val preferencias: StateFlow<Preferencias> = c.preferencias.preferencias
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preferencias())

    fun actualizarMusica() = c.media.iniciar()
    fun playPausa() = c.media.playPausa()
    fun siguiente() = c.media.siguiente()
    fun releer(m: Mensaje) = c.lectorVoz.leer(m.textoParaLeer())
}

/** Resumen: lo que suena, el último mensaje y accesos rápidos a Casa y Trabajo. */
@Composable
fun InicioScreen(onIr: (Destino) -> Unit) {
    val c = contenedor()
    val vm: InicioViewModel = viewModel { InicioViewModel(c) }
    val musica by vm.musica.collectAsStateWithLifecycle()
    val mensajes by vm.mensajes.collectAsStateWithLifecycle()
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val permisoNotificaciones = rememberPermiso(Permisos::accesoNotificaciones)
    val context = LocalContext.current
    val avisos = LocalAvisos.current

    LaunchedEffect(permisoNotificaciones) { vm.actualizarMusica() }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (!permisoNotificaciones) {
            AvisoPermiso(
                titulo = "Termina de configurar MiAuto",
                explicacion = "Activa el acceso a notificaciones para ver la música y escuchar tus mensajes.",
                textoBoton = "Ir a Ajustes",
                onActivar = { onIr(Destino.AJUSTES) },
            )
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            // Música
            Surface(
                onClick = { onIr(Destino.MUSICA) },
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Column(Modifier.fillMaxSize().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Caratula(musica.caratula, Modifier.size(120.dp))
                        Spacer(Modifier.width(20.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                musica.app ?: "Ahora suena",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                musica.titulo ?: "Nada sonando",
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                musica.artista ?: "Toca para ir a Música",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    // Sin reproductor activo no hay nada que controlar: los botones se ocultan.
                    if (musica.activo) {
                        Spacer(Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            FilledIconButton(onClick = vm::playPausa, modifier = Modifier.size(80.dp)) {
                                Icon(
                                    if (musica.reproduciendo) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (musica.reproduciendo) "Pausar" else "Reproducir",
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                            FilledTonalIconButton(onClick = vm::siguiente, modifier = Modifier.size(80.dp)) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", modifier = Modifier.size(44.dp))
                            }
                        }
                    }
                }
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val ultimo = mensajes.firstOrNull()
                    if (ultimo != null) {
                        TarjetaMensaje(ultimo, onClick = { vm.releer(ultimo) }, lineas = 3)
                    } else {
                        Surface(
                            onClick = { onIr(Destino.MENSAJES) },
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    "Sin mensajes nuevos",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    BotonGrande(
                        texto = "Casa",
                        icono = Icons.Rounded.Home,
                        destacado = true,
                        compacto = true,
                        onClick = { avisos.navegarA(context, prefs.navegador, prefs.direccionCasa, "Casa") },
                        modifier = Modifier.weight(1f),
                    )
                    BotonGrande(
                        texto = "Trabajo",
                        icono = Icons.Rounded.Work,
                        destacado = true,
                        compacto = true,
                        onClick = { avisos.navegarA(context, prefs.navegador, prefs.direccionTrabajo, "Trabajo") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
