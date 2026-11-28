package com.miauto.app.util

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.miauto.app.services.NotificacionesService

/** Comprueba permisos y abre la pantalla del sistema donde se activan. */
object Permisos {

    fun accesoNotificaciones(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun mostrarSobreApps(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun bluetooth(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || concedido(context, Manifest.permission.BLUETOOTH_CONNECT)

    fun notificaciones(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            concedido(context, Manifest.permission.POST_NOTIFICATIONS)

    fun llamadas(context: Context): Boolean = concedido(context, Manifest.permission.CALL_PHONE)

    fun microfono(context: Context): Boolean = concedido(context, Manifest.permission.RECORD_AUDIO)

    fun contactos(context: Context): Boolean = concedido(context, Manifest.permission.READ_CONTACTS)

    fun ubicacion(context: Context): Boolean = concedido(context, Manifest.permission.ACCESS_FINE_LOCATION)

    /** Nombre del permiso que hay que pedir en tiempo de ejecución, o null si en esta versión no hace falta. */
    val permisoBluetooth: String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Manifest.permission.BLUETOOTH_CONNECT else null

    val permisoNotificaciones: String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.POST_NOTIFICATIONS else null

    fun abrirAccesoNotificaciones(context: Context) {
        val componente = ComponentName(context, NotificacionesService::class.java).flattenToString()
        val directo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, componente)
        } else {
            null
        }
        if (directo == null || !abrir(context, directo)) {
            abrir(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    fun abrirMostrarSobreApps(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
        if (!abrir(context, intent)) abrirDetallesApp(context)
    }

    /** Pantalla "Información de la app": útil si el usuario rechazó un permiso dos veces. */
    fun abrirDetallesApp(context: Context) {
        abrir(
            context,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }

    private fun concedido(context: Context, permiso: String): Boolean =
        ContextCompat.checkSelfPermission(context, permiso) == PackageManager.PERMISSION_GRANTED

    private fun abrir(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}
