package com.miauto.app.ui.componentes

import android.content.Context
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.miauto.app.Contenedor
import com.miauto.app.MiAutoApp
import com.miauto.app.data.modelo.Navegador
import com.miauto.app.util.AppsExternas
import com.miauto.app.util.ResultadoApertura
import com.miauto.app.util.VolverAMiAuto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Acceso a los repositorios compartidos desde cualquier pantalla. */
@Composable
fun contenedor(): Contenedor = (LocalContext.current.applicationContext as MiAutoApp).contenedor

/** Mensajes breves en la parte inferior (Snackbar). */
class Avisos(private val host: SnackbarHostState, private val alcance: CoroutineScope) {
    fun mostrar(mensaje: String, accion: String? = null, alAccion: () -> Unit = {}) {
        alcance.launch {
            host.currentSnackbarData?.dismiss()
            val resultado = host.showSnackbar(
                message = mensaje,
                actionLabel = accion,
                duration = if (accion != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (resultado == SnackbarResult.ActionPerformed) alAccion()
        }
    }

    /** Traduce el resultado de abrir otra app a un mensaje claro. */
    fun resultado(context: Context, resultado: ResultadoApertura, nombreApp: String, paquete: String? = null) {
        when (resultado) {
            ResultadoApertura.OK -> Unit
            ResultadoApertura.NO_INSTALADA ->
                if (paquete != null) {
                    mostrar("$nombreApp no está instalada.", "Instalar") { AppsExternas.abrirPlayStore(context, paquete) }
                } else {
                    mostrar("No hay ninguna app para abrir $nombreApp.")
                }
            ResultadoApertura.ERROR -> mostrar("No se pudo abrir $nombreApp.")
        }
    }

    fun navegarA(context: Context, navegador: Navegador, direccion: String, lugar: String) {
        if (direccion.isBlank()) {
            mostrar("Configura la dirección de $lugar en Ajustes.")
            return
        }
        val r = AppsExternas.navegar(context, navegador, direccion)
        resultado(context, r, navegador.nombre, navegador.paquete)
        // MiAuto vuelve al frente y Google Maps queda en ventana flotante (imagen en imagen).
        if (r == ResultadoApertura.OK) VolverAMiAuto.programar(context, 5_000L)
    }
}

val LocalAvisos = staticCompositionLocalOf<Avisos> { error("Avisos no disponible") }

/**
 * Estado de un permiso que se vuelve a comprobar cada vez que la app vuelve al frente
 * (por ejemplo, al regresar de la pantalla de Ajustes del teléfono).
 */
@Composable
fun rememberPermiso(comprobar: (Context) -> Boolean): Boolean {
    val context = LocalContext.current
    var concedido by remember { mutableStateOf(comprobar(context)) }
    LifecycleResumeEffect(Unit) {
        concedido = comprobar(context)
        onPauseOrDispose { }
    }
    return concedido
}

/** Texto para mostrar una dirección guardada: si son coordenadas GPS, no se muestran los números. */
fun mostrarDireccion(direccion: String, siVacia: String): String = when {
    direccion.isBlank() -> siVacia
    com.miauto.app.services.voz.InterpreteOrdenes.sonCoordenadas(direccion) -> "Ubicación guardada (GPS)"
    else -> direccion
}
