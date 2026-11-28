package com.miauto.app.data.modelo

import android.content.Context
import android.graphics.Bitmap
import android.provider.Telephony
import java.util.UUID

/** Apps de mensajería que MiAuto sabe leer. */
enum class AppMensajeria(val nombre: String, val paquetes: Set<String>) {
    WHATSAPP("WhatsApp", setOf("com.whatsapp", "com.whatsapp.w4b")),
    TELEGRAM(
        "Telegram",
        setOf("org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.plus", "org.thunderdog.challegram"),
    ),
    SMS(
        "SMS",
        setOf(
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.android.mms",
            "com.android.messaging",
        ),
    );

    companion object {
        fun desdePaquete(context: Context, paquete: String): AppMensajeria? =
            entries.firstOrNull { paquete in it.paquetes }
                ?: if (paquete == Telephony.Sms.getDefaultSmsPackage(context)) SMS else null
    }
}

data class Mensaje(
    val app: AppMensajeria,
    val remitente: String,
    val texto: String,
    /** Nombre del grupo, si el mensaje viene de un chat grupal. */
    val conversacion: String? = null,
    val hora: Long = System.currentTimeMillis(),
    val id: String = UUID.randomUUID().toString(),
) {
    fun textoParaLeer(): String =
        if (conversacion != null) "Mensaje de $remitente en $conversacion: $texto"
        else "Mensaje de $remitente: $texto"
}

data class EstadoMusica(
    /** false si falta el acceso a notificaciones (necesario para ver el reproductor). */
    val permiso: Boolean = true,
    /** true si hay un reproductor con sesión activa. */
    val activo: Boolean = false,
    val reproduciendo: Boolean = false,
    val titulo: String? = null,
    val artista: String? = null,
    val app: String? = null,
    val paquete: String? = null,
    val caratula: Bitmap? = null,
)

enum class Navegador(val nombre: String, val paquete: String) {
    GOOGLE_MAPS("Google Maps", "com.google.android.apps.maps"),
    WAZE("Waze", "com.waze"),
}

data class Favorito(val nombre: String = "", val numero: String = "") {
    val vacio: Boolean get() = numero.isBlank()
}

data class DispositivoBt(val nombre: String, val direccion: String)

data class Preferencias(
    val lecturaActiva: Boolean = true,
    val appsLeidas: Set<AppMensajeria> = AppMensajeria.entries.toSet(),
    val navegador: Navegador = Navegador.GOOGLE_MAPS,
    val direccionCasa: String = "",
    val direccionTrabajo: String = "",
    val autoDireccion: String? = null,
    val autoNombre: String? = null,
    val abrirAlConectar: Boolean = true,
    val favoritos: List<Favorito> = List(PreferenciasDefaults.FAVORITOS) { Favorito() },
)

object PreferenciasDefaults {
    const val FAVORITOS = 3
}
