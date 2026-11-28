package com.miauto.app

import android.app.Application
import android.content.Context
import com.miauto.app.data.MediaRepository
import com.miauto.app.data.MensajesRepository
import com.miauto.app.data.PreferenciasRepository
import com.miauto.app.services.LectorVoz
import com.miauto.app.services.voz.AsistenteVoz

class MiAutoApp : Application() {
    lateinit var contenedor: Contenedor
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = Contenedor(this)
    }
}

/** Objetos compartidos por toda la app (inyección de dependencias manual y simple). */
class Contenedor(context: Context) {
    /** true mientras MiAuto está abierta. Al cerrarla con la despedida deja de leer y escuchar. */
    @Volatile
    var appActiva: Boolean = false

    val preferencias = PreferenciasRepository(context)
    val mensajes = MensajesRepository()
    val media = MediaRepository(context)
    val lectorVoz: LectorVoz by lazy { LectorVoz(context) }
    val asistente: AsistenteVoz by lazy {
        AsistenteVoz(context, lectorVoz, media, mensajes, preferencias).also { it.appActiva = { appActiva } }
    }
}
