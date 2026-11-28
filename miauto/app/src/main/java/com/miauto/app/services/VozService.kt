package com.miauto.app.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.miauto.app.MainActivity
import com.miauto.app.MiAutoApp
import com.miauto.app.R
import com.miauto.app.util.Permisos

/**
 * Servicio en primer plano que mantiene el micrófono escuchando «Waton»
 * aunque la pantalla se apague o MiAuto quede detrás de Maps.
 * Android exige mostrar una notificación fija mientras escucha.
 */
class VozService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Permisos.microfono(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        crearCanal()
        val abrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notificacion = NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("MiAuto te escucha")
            .setContentText("Di «Waton» y tu orden")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(abrir)
            .build()
        val tipo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
        try {
            ServiceCompat.startForeground(this, ID_NOTIFICACION, notificacion, tipo)
        } catch (e: RuntimeException) {
            // Android no permite iniciar el micrófono desde segundo plano.
            stopSelf()
            return START_NOT_STICKY
        }
        (application as MiAutoApp).contenedor.asistente.iniciar()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        (application as MiAutoApp).contenedor.asistente.detener()
        super.onDestroy()
    }

    private fun crearCanal() {
        val canal = NotificationChannel(CANAL, getString(R.string.canal_voz), NotificationManager.IMPORTANCE_LOW)
            .apply { description = getString(R.string.canal_voz_desc) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    companion object {
        private const val CANAL = "asistente_voz"
        private const val ID_NOTIFICACION = 2001

        /** Llamar solo con MiAuto visible: Android no deja abrir el micrófono desde segundo plano. */
        fun iniciar(context: Context) {
            if (!Permisos.microfono(context)) return
            try {
                ContextCompat.startForegroundService(context, Intent(context, VozService::class.java))
            } catch (e: RuntimeException) {
                // Por ejemplo ForegroundServiceStartNotAllowedException: se reintenta al volver a la app.
            }
        }

        fun detener(context: Context) {
            context.stopService(Intent(context, VozService::class.java))
        }
    }
}
