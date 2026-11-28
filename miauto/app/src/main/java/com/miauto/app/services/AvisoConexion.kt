package com.miauto.app.services

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.miauto.app.MainActivity
import com.miauto.app.R
import com.miauto.app.util.Permisos

/**
 * Abre MiAuto cuando se conecta el auto.
 * Android solo permite abrir una app desde segundo plano si tiene el permiso
 * "Mostrar sobre otras apps"; si no lo tiene, se muestra una notificación para tocar.
 */
object AvisoConexion {

    private const val CANAL = "conexion_auto"
    private const val ID_NOTIFICACION = 1001

    fun abrirMiAuto(context: Context) {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        if (Settings.canDrawOverlays(context)) {
            try {
                context.startActivity(intent)
                return
            } catch (e: RuntimeException) {
                // Algunos fabricantes bloquean igual el arranque: se usa la notificación.
            }
        }
        mostrarNotificacion(context, intent)
    }

    @SuppressLint("MissingPermission")
    private fun mostrarNotificacion(context: Context, intent: Intent) {
        if (!Permisos.notificaciones(context)) return
        crearCanal(context)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Auto conectado")
            .setContentText("Toca para abrir MiAuto")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_NOTIFICACION, notificacion)
    }

    private fun crearCanal(context: Context) {
        val canal = NotificationChannel(
            CANAL,
            context.getString(R.string.canal_conexion),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = context.getString(R.string.canal_conexion_desc) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }
}
