package com.miauto.app.data

import com.miauto.app.data.modelo.Mensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Últimos mensajes recibidos (solo en memoria).
 * Filtra duplicados: WhatsApp y otras apps vuelven a publicar la misma
 * notificación varias veces, y no queremos leer dos veces lo mismo.
 */
class MensajesRepository {

    private val _mensajes = MutableStateFlow<List<Mensaje>>(emptyList())
    val mensajes: StateFlow<List<Mensaje>> = _mensajes.asStateFlow()

    /** Huella del mensaje → momento en que se vio por última vez. */
    private val vistos = LinkedHashMap<String, Long>()

    /** Devuelve true si el mensaje es nuevo (y por lo tanto debe leerse). */
    @Synchronized
    fun agregar(mensaje: Mensaje): Boolean {
        val ahora = System.currentTimeMillis()
        vistos.entries.removeAll { ahora - it.value > VENTANA_DUPLICADOS_MS }

        val huella = listOf(mensaje.app.name, mensaje.remitente, mensaje.conversacion, mensaje.texto).joinToString("|")
        if (vistos.containsKey(huella)) return false
        vistos[huella] = ahora

        _mensajes.update { (listOf(mensaje) + it).take(MAXIMO) }
        return true
    }

    fun limpiar() {
        _mensajes.value = emptyList()
    }

    private companion object {
        const val MAXIMO = 50
        const val VENTANA_DUPLICADOS_MS = 10 * 60 * 1000L
    }
}
