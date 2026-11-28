package com.miauto.app.util

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.miauto.app.MainActivity
import com.miauto.app.MiAutoApp

/**
 * Trae MiAuto de vuelta al frente unos segundos después de abrir otra app (Spotify, Maps…).
 * Android solo lo permite si MiAuto tiene el permiso «Mostrar sobre otras apps».
 */
object VolverAMiAuto {
    private val principal = Handler(Looper.getMainLooper())

    fun programar(context: Context, despuesDeMs: Long) {
        val app = context.applicationContext
        principal.postDelayed({
            if (!(app as MiAutoApp).contenedor.appActiva || !Settings.canDrawOverlays(app)) return@postDelayed
            try {
                app.startActivity(
                    Intent(app, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                )
            } catch (e: RuntimeException) {
                // Algunos fabricantes lo bloquean igual; el usuario vuelve con el botón de apps recientes.
            }
        }, despuesDeMs)
    }
}
