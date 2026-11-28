package com.miauto.app.ui.ajustes

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miauto.app.data.PreferenciasRepository
import com.miauto.app.data.modelo.AppMensajeria
import com.miauto.app.data.modelo.DispositivoBt
import com.miauto.app.data.modelo.Favorito
import com.miauto.app.data.modelo.Navegador
import com.miauto.app.data.modelo.Preferencias
import com.miauto.app.services.EstadoVoz
import com.miauto.app.services.LectorVoz
import com.miauto.app.util.Bluetooth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AjustesViewModel(
    private val appContext: Context,
    private val repo: PreferenciasRepository,
    private val lector: LectorVoz,
) : ViewModel() {

    val preferencias: StateFlow<Preferencias> = repo.preferencias
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preferencias())

    val estadoVoz: StateFlow<EstadoVoz> = lector.estado

    private val _dispositivos = MutableStateFlow<List<DispositivoBt>>(emptyList())
    val dispositivos: StateFlow<List<DispositivoBt>> = _dispositivos.asStateFlow()

    fun cargarDispositivos() {
        _dispositivos.value = Bluetooth.emparejados(appContext)
    }

    fun cambiarLectura(activa: Boolean) = guardar { repo.actualizarLectura(activa) }
    fun cambiarEscucharWaton(escuchar: Boolean) = guardar { repo.actualizarEscucharWaton(escuchar) }
    fun alternarApp(app: AppMensajeria, leer: Boolean) = guardar { repo.alternarApp(app, leer) }
    fun cambiarNavegador(navegador: Navegador) = guardar { repo.actualizarNavegador(navegador) }
    fun guardarDirecciones(casa: String, trabajo: String) = guardar { repo.actualizarDirecciones(casa, trabajo) }
    fun elegirAuto(dispositivo: DispositivoBt?) = guardar { repo.actualizarAuto(dispositivo?.direccion, dispositivo?.nombre) }
    fun cambiarAbrirAlConectar(abrir: Boolean) = guardar { repo.actualizarAbrirAlConectar(abrir) }
    fun guardarFavoritos(favoritos: List<Favorito>) = guardar { repo.actualizarFavoritos(favoritos) }

    fun probarVoz() = lector.leer("¡Hola, watonsito! La lectura de mensajes funciona correctamente.")

    private fun guardar(accion: suspend () -> Unit) {
        viewModelScope.launch { accion() }
    }
}
