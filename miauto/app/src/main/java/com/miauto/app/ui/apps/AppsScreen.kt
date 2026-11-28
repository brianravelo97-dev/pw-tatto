package com.miauto.app.ui.apps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.miauto.app.data.modelo.Navegador
import com.miauto.app.ui.componentes.IconoApp
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.navegacion.Destino
import com.miauto.app.ui.theme.Azul
import com.miauto.app.ui.theme.Celeste
import com.miauto.app.ui.theme.Naranja
import com.miauto.app.ui.theme.Superficie3
import com.miauto.app.ui.theme.Verde
import com.miauto.app.util.AppsExternas

private data class Acceso(val nombre: String, val icono: ImageVector, val color: Color, val accion: Accion)

private sealed interface Accion {
    data class Ir(val destino: Destino) : Accion
    data class Abrir(val paquete: String) : Accion
    data object Salir : Accion
}

private val Accesos = listOf(
    Acceso("Mapas", Icons.Rounded.Navigation, Verde, Accion.Ir(Destino.MAPAS)),
    Acceso("Música", Icons.Rounded.MusicNote, Naranja, Accion.Ir(Destino.MUSICA)),
    Acceso("Mensajes", Icons.Rounded.ChatBubble, Azul, Accion.Ir(Destino.MENSAJES)),
    Acceso("Teléfono", Icons.Rounded.Call, Verde, Accion.Ir(Destino.TELEFONO)),
    Acceso("Spotify", Icons.Rounded.GraphicEq, Color(0xFF1DB954), Accion.Abrir(AppsExternas.SPOTIFY)),
    Acceso("YouTube Music", Icons.Rounded.PlayCircleFilled, Color(0xFFFF3D3D), Accion.Abrir(AppsExternas.YOUTUBE_MUSIC)),
    Acceso("Waze", Icons.Rounded.Explore, Celeste, Accion.Abrir(Navegador.WAZE.paquete)),
    Acceso("Ajustes", Icons.Rounded.Settings, Superficie3, Accion.Ir(Destino.AJUSTES)),
    Acceso("Salir", Icons.Rounded.PowerSettingsNew, Color(0xFF8E3B3B), Accion.Salir),
)

/** Cuadrícula de apps (se abre tocando Inicio dos veces). */
@Composable
fun AppsScreen(onIr: (Destino) -> Unit, onSalir: () -> Unit) {
    val context = LocalContext.current
    val avisos = LocalAvisos.current
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        Accesos.chunked(COLUMNAS).forEach { fila ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                fila.forEach { a ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable(role = Role.Button) {
                                when (val accion = a.accion) {
                                    is Accion.Ir -> onIr(accion.destino)
                                    is Accion.Abrir ->
                                        avisos.resultado(context, AppsExternas.abrirApp(context, accion.paquete), a.nombre, accion.paquete)
                                    Accion.Salir -> onSalir()
                                }
                            }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box { IconoApp(a.icono, a.color, tamano = 76.dp) }
                        Text(a.nombre, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    }
                }
                // Completa la última fila para que los íconos queden alineados.
                repeat(COLUMNAS - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private const val COLUMNAS = 5
