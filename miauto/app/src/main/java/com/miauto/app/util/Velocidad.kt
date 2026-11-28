package com.miauto.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.roundToInt

/** Ubicación actual como «latitud,longitud» (para guardar Casa o Trabajo sin escribir la dirección). */
object UbicacionActual {
    @SuppressLint("MissingPermission")
    fun obtener(context: Context, alObtener: (String?) -> Unit) {
        val gestor = context.getSystemService(LocationManager::class.java)
        if (gestor == null || !Permisos.ubicacion(context)) {
            alObtener(null)
            return
        }
        val proveedor = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .firstOrNull { gestor.isProviderEnabled(it) }
        if (proveedor == null) {
            alObtener(null)
            return
        }
        val reciente = gestor.getLastKnownLocation(proveedor)
        if (reciente != null && System.currentTimeMillis() - reciente.time < 2 * 60_000L) {
            alObtener(formato(reciente))
            return
        }
        val oyente = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                gestor.removeUpdates(this)
                alObtener(formato(location))
            }

            @Deprecated("Requerido en Android 10")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
        try {
            gestor.requestLocationUpdates(proveedor, 0L, 0f, oyente, Looper.getMainLooper())
        } catch (e: RuntimeException) {
            alObtener(null)
        }
    }

    private fun formato(l: Location): String = "%.6f,%.6f".format(java.util.Locale.US, l.latitude, l.longitude)
}

/** Velocidad del auto en km/h a partir del GPS del teléfono. Emite null si no hay permiso o GPS. */
object Velocidad {

    @SuppressLint("MissingPermission") // Se comprueba Permisos.ubicacion() antes de pedir actualizaciones.
    fun kmh(context: Context): Flow<Int?> = callbackFlow {
        val gestor = context.getSystemService(LocationManager::class.java)
        if (gestor == null || !Permisos.ubicacion(context) || !gestor.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        // Se implementan todos los métodos: en Android 10 no tienen implementación por defecto.
        val oyente = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                trySend(if (location.hasSpeed()) (location.speed * 3.6f).roundToInt().coerceAtLeast(0) else 0)
            }

            @Deprecated("Requerido en Android 10")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) {
                trySend(null)
            }
        }
        try {
            gestor.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1_000L, 0f, oyente, Looper.getMainLooper())
        } catch (e: RuntimeException) {
            trySend(null)
        }
        awaitClose { gestor.removeUpdates(oyente) }
    }.distinctUntilChanged()
}
