package com.miauto.app.data

import com.miauto.app.data.modelo.AppMensajeria
import com.miauto.app.data.modelo.Mensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Últimos mensajes recibidos (solo en memoria) y cuáles aún no se han visto en pantalla.
 * Filtra duplicados: WhatsApp y otras apps vuelven a publicar la misma notificación varias veces.
 */
class MensajesRepository {

    private val _mensajes = MutableStateFlow<List<Mensaje>>(emptyList())
    val mensajes: StateFlow<List<Mensaje>> = _mensajes.asStateFlow()

    /** Ids de mensajes que llegaron y aún no se han visto en su pestaña. */
    private val _noVistos = MutableStateFlow<Set<String>>(emptySet())
    val noVistos: StateFlow<Set<String>> = _noVistos.asStateFlow()

    /** Huella del mensaje → momento en que se vio por última vez. */
    private val huellas = LinkedHashMap<String, Long>()

    /** Devuelve true si el mensaje es nuevo (y por lo tanto debe leerse). */
    @Synchronized
    fun agregar(mensaje: Mensaje): Boolean {
        val ahora = System.currentTimeMillis()
        huellas.entries.removeAll { ahora - it.value > VENTANA_DUPLICADOS_MS }

        val huella = listOf(mensaje.app.name, mensaje.remitente, mensaje.conversacion, mensaje.texto).joinToString("|")
        if (huellas.containsKey(huella)) return false
        huellas[huella] = ahora

        _mensajes.update { (listOf(mensaje) + it).take(MAXIMO) }
        _noVistos.update { previos -> (previos + mensaje.id).filterTo(mutableSetOf()) { id -> _mensajes.value.any { it.id == id } } }
        return true
    }

    fun marcarVistos(app: AppMensajeria) {
        val deLaApp = _mensajes.value.filter { it.app == app }.map { it.id }.toSet()
        _noVistos.update { it - deLaApp }
    }

    fun limpiar() {
        _mensajes.value = emptyList()
        _noVistos.value = emptySet()
    }

    private companion object {
        const val MAXIMO = 80
        const val VENTANA_DUPLICADOS_MS = 10 * 60 * 1000L
    }
}
