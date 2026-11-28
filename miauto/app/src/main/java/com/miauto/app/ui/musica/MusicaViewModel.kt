package com.miauto.app.ui.musica

import androidx.lifecycle.ViewModel
import com.miauto.app.data.MediaRepository
import com.miauto.app.data.modelo.EstadoMusica
import kotlinx.coroutines.flow.StateFlow

class MusicaViewModel(private val media: MediaRepository) : ViewModel() {
    val estado: StateFlow<EstadoMusica> = media.estado

    /** Se llama al mostrar la pantalla y al volver de Ajustes por si se activó el permiso. */
    fun actualizar() = media.iniciar()
    fun playPausa() = media.playPausa()
    fun siguiente() = media.siguiente()
    fun anterior() = media.anterior()
}
