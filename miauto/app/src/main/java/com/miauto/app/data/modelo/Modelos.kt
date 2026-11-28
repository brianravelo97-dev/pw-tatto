package com.miauto.app.data.modelo

import android.content.Context
import android.graphics.Bitmap
import android.provider.Telephony
import java.util.UUID

/** Apps cuyas notificaciones MiAuto muestra y lee. El orden es el de las pestañas de Mensajes. */
enum class AppMensajeria(val nombre: String, val paquetes: Set<String>, val esCorreo: Boolean = false) {
    WHATSAPP("WhatsApp", setOf("com.whatsapp", "com.whatsapp.w4b")),
    TEAMS("Teams", setOf("com.microsoft.teams")),
    CORREO(
        "Correo",
        setOf(
            "com.google.android.gm",
            "com.google.android.gm.lite",
            "com.microsoft.office.outlook",
            "com.samsung.android.email.provider",
        ),
        esCorreo = true,
    ),
    SMS(
        "SMS",
        setOf(
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.android.mms",
            "com.android.messaging",
        ),
    ),
    TELEGRAM(
        "Telegram",
        setOf("org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.plus", "org.thunderdog.challegram"),
    );

    companion object {
        fun desdePaquete(context: Context, paquete: String): AppMensajeria? =
            entries.firstOrNull { paquete in it.paquetes }
                ?: if (paquete == Telephony.Sms.getDefaultSmsPackage(context)) SMS else null

        /** Nombre visible de la app de correo (Gmail, Outlook…). */
        fun nombreCorreo(paquete: String): String = when (paquete) {
            "com.google.android.gm", "com.google.android.gm.lite" -> "Gmail"
            "com.microsoft.office.outlook" -> "Outlook"
            "com.samsung.android.email.provider" -> "Samsung Email"
            else -> "Correo"
        }
    }
}

data class Mensaje(
    val app: AppMensajeria,
    /** Quién lo envía. */
    val remitente: String,
    /** Texto del mensaje, o asunto si es un correo. */
    val texto: String,
    /** Nombre del grupo, si viene de un chat grupal. */
    val conversacion: String? = null,
    /** Comienzo del cuerpo del correo (solo correos). */
    val detalle: String? = null,
    /** Gmail, Outlook… (solo correos). */
    val origen: String? = null,
    val hora: Long = System.currentTimeMillis(),
    val id: String = UUID.randomUUID().toString(),
) {
    fun textoParaLeer(): String = when {
        app.esCorreo -> buildString {
            append("Correo de $remitente. Asunto: $texto.")
            detalle?.takeIf { it.isNotBlank() }?.let { append(" ${it.take(LARGO_MAXIMO_CORREO)}") }
        }
        conversacion != null -> "Mensaje de $remitente en $conversacion: $texto"
        else -> "Mensaje de $remitente por ${app.nombre}: $texto"
    }

    fun preguntaCorreo(): String = "Waton, te llegó un correo de $remitente. ¿Quieres que lo lea?"

    private companion object {
        const val LARGO_MAXIMO_CORREO = 300
    }
}

data class EstadoMusica(
    /** false si falta el acceso a notificaciones (necesario para ver el reproductor). */
    val permiso: Boolean = true,
    /** true si hay un reproductor con sesión activa. */
    val activo: Boolean = false,
    val reproduciendo: Boolean = false,
    val titulo: String? = null,
    val artista: String? = null,
    val album: String? = null,
    val app: String? = null,
    val paquete: String? = null,
    val caratula: Bitmap? = null,
    val duracionMs: Long = 0L,
    /** Posición en el momento [actualizadoEn] (reloj SystemClock.elapsedRealtime). */
    val posicionMs: Long = 0L,
    val actualizadoEn: Long = 0L,
    val velocidad: Float = 1f,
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
    val escucharWaton: Boolean = true,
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
