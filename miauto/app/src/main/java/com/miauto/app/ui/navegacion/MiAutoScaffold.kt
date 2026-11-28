package com.miauto.app.ui.navegacion

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.core.content.ContextCompat
import com.miauto.app.ui.componentes.despedidaSegunHora
import com.miauto.app.ui.componentes.PantallaLogo
import com.miauto.app.ui.componentes.saludoSegunHora
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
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

private enum class FaseApp { BIENVENIDA, APP, DESPEDIDA }

private const val DURACION_BIENVENIDA_MS = 2_600L
private const val DURACION_MAXIMA_DESPEDIDA_MS = 4_000L

private tailrec fun Context.buscarActividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActividad()
    else -> null
}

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

    // Bienvenida con logo y saludo; despedida con logo al salir.
    var fase by rememberSaveable { mutableStateOf(FaseApp.BIENVENIDA) }
    val saludo = remember { saludoSegunHora() }

    // Al abrir MiAuto se piden el micrófono (Waton) y la ubicación (velocímetro) si faltan.
    val pedirPermisos = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (Permisos.microfono(context)) VozService.iniciar(context)
    }

    LaunchedEffect(Unit) {
        if (fase == FaseApp.BIENVENIDA) {
            c.lectorVoz.leer(saludo)
            delay(DURACION_BIENVENIDA_MS)
            fase = FaseApp.APP
        }
        val faltan = listOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.ACCESS_FINE_LOCATION)
            .filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (faltan.isNotEmpty()) pedirPermisos.launch(faltan.toTypedArray())
    }

    // Despedida: deja de escuchar y de leer mensajes, dice «¡Buenas noches, waton!» y se cierra al tiro.
    val despedida = remember(fase) { despedidaSegunHora() }
    LaunchedEffect(fase) {
        if (fase != FaseApp.DESPEDIDA) return@LaunchedEffect
        c.appActiva = false
        c.lectorVoz.detener()
        VozService.detener(context)
        val termino = CompletableDeferred<Unit>()
        c.lectorVoz.leer(despedida) { termino.complete(Unit) }
        withTimeoutOrNull(DURACION_MAXIMA_DESPEDIDA_MS) { termino.await() }
        context.buscarActividad()?.finishAndRemoveTask()
    }

    BackHandler(enabled = fase == FaseApp.APP) { fase = FaseApp.DESPEDIDA }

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
                            Destino.APPS -> AppsScreen(onIr = { destino = it }, onSalir = { fase = FaseApp.DESPEDIDA })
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
            AnimatedVisibility(visible = fase != FaseApp.APP, enter = fadeIn(), exit = fadeOut(tween(500))) {
                PantallaLogo(
                    texto = if (fase == FaseApp.DESPEDIDA) despedida else saludo,
                    despedida = fase == FaseApp.DESPEDIDA,
                )
            }
        }
    }
}
