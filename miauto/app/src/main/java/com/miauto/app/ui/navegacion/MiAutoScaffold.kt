package com.miauto.app.ui.navegacion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.miauto.app.ui.ajustes.AjustesScreen
import com.miauto.app.ui.componentes.Avisos
import com.miauto.app.ui.componentes.BarraEstado
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.inicio.InicioScreen
import com.miauto.app.ui.mapas.MapasScreen
import com.miauto.app.ui.mensajes.MensajesScreen
import com.miauto.app.ui.musica.MusicaScreen
import com.miauto.app.ui.telefono.TelefonoScreen

/** Estructura general: barra lateral a la izquierda, barra de estado arriba y la sección elegida. */
@Composable
fun MiAutoScaffold() {
    var destino by rememberSaveable { mutableStateOf(Destino.INICIO) }
    val snackbar = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    val avisos = remember { Avisos(snackbar, alcance) }

    CompositionLocalProvider(LocalAvisos provides avisos) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { relleno ->
            Row(Modifier.fillMaxSize().padding(relleno)) {
                BarraLateral(destino, onSeleccion = { destino = it })
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    BarraEstado(titulo = stringResource(destino.titulo))
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(start = 28.dp, end = 28.dp, bottom = 24.dp),
                    ) {
                        when (destino) {
                            Destino.INICIO -> InicioScreen(onIr = { destino = it })
                            Destino.MAPAS -> MapasScreen()
                            Destino.MUSICA -> MusicaScreen()
                            Destino.MENSAJES -> MensajesScreen()
                            Destino.TELEFONO -> TelefonoScreen()
                            Destino.AJUSTES -> AjustesScreen()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarraLateral(actual: Destino, onSeleccion: (Destino) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxHeight().width(120.dp)) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DestinosPrincipales.forEach { d ->
                ElementoLateral(d, seleccionado = d == actual, onClick = { onSeleccion(d) }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            ElementoLateral(
                Destino.AJUSTES,
                seleccionado = actual == Destino.AJUSTES,
                onClick = { onSeleccion(Destino.AJUSTES) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ElementoLateral(destino: Destino, seleccionado: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val fondo = if (seleccionado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val color = if (seleccionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = fondo,
        contentColor = color,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(destino.icono, contentDescription = null, modifier = Modifier.size(28.dp))
            Text(stringResource(destino.titulo), style = MaterialTheme.typography.labelMedium)
        }
    }
}
