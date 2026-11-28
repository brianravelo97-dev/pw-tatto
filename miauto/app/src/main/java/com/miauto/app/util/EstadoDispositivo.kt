package com.miauto.app.util

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.miauto.app.data.modelo.DispositivoBt
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

data class EstadoBateria(val nivel: Int = -1, val cargando: Boolean = false)

data class EstadoBluetooth(
    val disponible: Boolean = true,
    val activado: Boolean = false,
    val conectado: Boolean = false,
    val dispositivo: String? = null,
)

/** Batería en vivo, a partir del aviso del sistema ACTION_BATTERY_CHANGED. */
object Bateria {
    fun estado(context: Context): Flow<EstadoBateria> = callbackFlow {
        val receptor = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                trySend(leer(intent))
            }
        }
        val ultimo = ContextCompat.registerReceiver(
            context, receptor, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_EXPORTED,
        )
        ultimo?.let { trySend(leer(it)) }
        awaitClose { context.unregisterReceiver(receptor) }
    }.distinctUntilChanged()

    private fun leer(intent: Intent): EstadoBateria {
        val nivel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val escala = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val estado = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return EstadoBateria(
            nivel = if (nivel >= 0 && escala > 0) nivel * 100 / escala else -1,
            cargando = estado == BatteryManager.BATTERY_STATUS_CHARGING || estado == BatteryManager.BATTERY_STATUS_FULL,
        )
    }
}

/** Estado del Bluetooth y lista de dispositivos emparejados. */
@SuppressLint("MissingPermission") // Cada llamada protegida comprueba Permisos.bluetooth() antes.
object Bluetooth {

    private fun adaptador(context: Context): BluetoothAdapter? =
        context.getSystemService(BluetoothManager::class.java)?.adapter

    fun estado(context: Context): Flow<EstadoBluetooth> = callbackFlow {
        val adaptador = adaptador(context)
        if (adaptador == null) {
            trySend(EstadoBluetooth(disponible = false))
            awaitClose { }
            return@callbackFlow
        }
        var nombre: String? = null

        fun conectadoAhora(): Boolean =
            Permisos.bluetooth(context) && adaptador.isEnabled &&
                listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET).any {
                    adaptador.getProfileConnectionState(it) == BluetoothProfile.STATE_CONNECTED
                }

        fun emitir(conectado: Boolean = conectadoAhora()) {
            trySend(
                EstadoBluetooth(
                    disponible = true,
                    activado = adaptador.isEnabled,
                    conectado = conectado,
                    dispositivo = if (conectado) nombre else null,
                ),
            )
        }

        val receptor = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothDevice.ACTION_ACL_CONNECTED -> {
                        nombre = dispositivoDe(intent)?.takeIf { Permisos.bluetooth(context) }?.name
                        emitir(conectado = true)
                    }
                    BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                        nombre = null
                        emitir()
                    }
                    else -> emitir()
                }
            }
        }
        val filtro = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        ContextCompat.registerReceiver(context, receptor, filtro, ContextCompat.RECEIVER_EXPORTED)
        emitir()
        awaitClose { context.unregisterReceiver(receptor) }
    }.distinctUntilChanged()

    fun emparejados(context: Context): List<DispositivoBt> {
        if (!Permisos.bluetooth(context)) return emptyList()
        val adaptador = adaptador(context) ?: return emptyList()
        return try {
            adaptador.bondedDevices
                .map { DispositivoBt(nombre = it.name ?: it.address, direccion = it.address) }
                .sortedBy { it.nombre.lowercase() }
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    fun dispositivoDe(intent: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
}
