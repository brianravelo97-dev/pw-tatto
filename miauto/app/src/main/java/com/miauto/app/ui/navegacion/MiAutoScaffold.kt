package com.miauto.app.ui.navegacion

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.miauto.app.services.VozService
import com.miauto.app.ui.ajustes.AjustesScreen
import com.miauto.app.ui.apps.AppsScreen
import com.miauto.app.ui.componentes.Avisos
import com.miauto.app.ui.componentes.AvisoLectura
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.componentes.PanelVoz
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.ui.inicio.InicioScreen
import com.miauto.app.ui.mapas.MapasScreen
import com.miauto.app.ui.mensajes.MensajesScreen
import com.miauto.app.ui.musica.MusicaScreen
import com.miauto.app.ui.telefono.TelefonoScreen
import com.miauto.app.util.Permisos

/** Estructura general: dock a la izquierda, sección elegida y, encima, el aviso de lectura y el panel de voz. */
@Composable
fun MiAutoScaffold() {
    val c = contenedor()
    val context = LocalContext.current
    var destino by rememberSaveable { mutableStateOf(Destino.INICIO) }
    val snackbar = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    val avisos = remember { Avisos(snackbar, alcance) }

    val asistente by c.asistente.estado.collectAsStateWithLifecycle()
    val leyendo by c.lectorVoz.leyendo.collectAsStateWithLifecycle()
    val noVistos by c.mensajes.noVistos.collectAsStateWithLifecycle()

    // Al abrir MiAuto por primera vez se pide el micrófono para el asistente «Waton».
    val pedirMicrofono = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) VozService.iniciar(context)
    }
    LaunchedEffect(Unit) {
        if (!Permisos.microfono(context)) pedirMicrofono.launch(Manifest.permission.RECORD_AUDIO)
    }

    CompositionLocalProvider(LocalAvisos provides avisos) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { relleno ->
            Box(Modifier.fillMaxSize().padding(relleno)) {
                Row(Modifier.fillMaxSize()) {
                    Dock(
                        actual = destino,
                        mensajesNuevos = noVistos.size,
                        faseAsistente = asistente.fase,
                        onSeleccion = { destino = it },
                        onMicrofono = { c.asistente.activarManual() },
                    )
                    Box(Modifier.weight(1f).fillMaxHeight().padding(16.dp)) {
                        when (destino) {
                            Destino.INICIO -> InicioScreen(onIr = { destino = it })
                            Destino.APPS -> AppsScreen(onIr = { destino = it })
                            Destino.MAPAS -> MapasScreen()
                            Destino.MUSICA -> MusicaScreen()
                            Destino.MENSAJES -> MensajesScreen()
                            Destino.TELEFONO -> TelefonoScreen()
                            Destino.AJUSTES -> AjustesScreen()
                        }
                    }
                }
                AvisoLectura(
                    mensaje = leyendo,
                    onDetener = { c.lectorVoz.detener() },
                    modifier = Modifier.align(Alignment.TopCenter).padding(start = 96.dp),
                )
                PanelVoz(estado = asistente, onCerrar = { c.asistente.cancelar() }, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
