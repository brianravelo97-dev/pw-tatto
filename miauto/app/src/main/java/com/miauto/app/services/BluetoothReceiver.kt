package com.miauto.app.services

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.miauto.app.MiAutoApp
import com.miauto.app.util.Bluetooth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Se activa cuando el teléfono se conecta a un dispositivo Bluetooth. */
class BluetoothReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
        val direccion = Bluetooth.dispositivoDe(intent)?.address ?: return

        val pendiente = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val app = context.applicationContext as MiAutoApp
                val prefs = app.contenedor.preferencias.preferencias.first()
                if (prefs.abrirAlConectar && prefs.autoDireccion == direccion) {
                    AvisoConexion.abrirMiAuto(context.applicationContext)
                }
            } finally {
                pendiente.finish()
            }
        }
    }
}
