package com.miauto.app.ui.mensajes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miauto.app.data.MensajesRepository
import com.miauto.app.data.PreferenciasRepository
import com.miauto.app.data.modelo.Mensaje
import com.miauto.app.data.modelo.Preferencias
import com.miauto.app.services.EstadoVoz
import com.miauto.app.services.LectorVoz
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MensajesViewModel(
    private val mensajesRepo: MensajesRepository,
    private val preferenciasRepo: PreferenciasRepository,
    private val lector: LectorVoz,
) : ViewModel() {

    val mensajes: StateFlow<List<Mensaje>> = mensajesRepo.mensajes
    val estadoVoz: StateFlow<EstadoVoz> = lector.estado
    val preferencias: StateFlow<Preferencias> = preferenciasRepo.preferencias
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preferencias())

    fun cambiarLectura(activa: Boolean) {
        viewModelScope.launch { preferenciasRepo.actualizarLectura(activa) }
        if (!activa) lector.detener()
    }

    fun releer(mensaje: Mensaje) = lector.leer(mensaje.textoParaLeer())

    fun limpiar() = mensajesRepo.limpiar()
}
