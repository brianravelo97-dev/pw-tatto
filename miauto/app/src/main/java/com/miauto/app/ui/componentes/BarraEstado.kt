package com.miauto.app.ui.componentes

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.miauto.app.ui.theme.Acento
import com.miauto.app.ui.theme.Exito
import com.miauto.app.ui.theme.Peligro
import com.miauto.app.util.Bateria
import com.miauto.app.util.Bluetooth
import com.miauto.app.util.EstadoBateria
import com.miauto.app.util.EstadoBluetooth
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val FormatoHora = DateTimeFormatter.ofPattern("HH:mm")

/** Barra superior: título de la sección, Bluetooth, batería y reloj. */
@Composable
fun BarraEstado(titulo: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bateria by remember { Bateria.estado(context) }.collectAsStateWithLifecycle(EstadoBateria())
    val bluetooth by remember { Bluetooth.estado(context) }.collectAsStateWithLifecycle(EstadoBluetooth())
    val hora by produceState(LocalTime.now().format(FormatoHora)) {
        while (true) {
            value = LocalTime.now().format(FormatoHora)
            delay(1_000L - System.currentTimeMillis() % 1_000L)
        }
    }

    Row(
        modifier = modifier.fillMaxWidth().height(72.dp).padding(horizontal = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(titulo, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.weight(1f))

        if (bluetooth.disponible) {
            val (icono, color) = when {
                bluetooth.conectado -> Icons.Rounded.BluetoothConnected to Acento
                bluetooth.activado -> Icons.Rounded.Bluetooth to MaterialTheme.colorScheme.onSurfaceVariant
                else -> Icons.Rounded.BluetoothDisabled to MaterialTheme.colorScheme.onSurfaceVariant
            }
            Icon(icono, contentDescription = "Bluetooth", tint = color, modifier = Modifier.size(28.dp))
            bluetooth.dispositivo?.let {
                Spacer(Modifier.width(6.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(140.dp),
                )
            }
            Spacer(Modifier.width(24.dp))
        }

        if (bateria.nivel >= 0) {
            val (icono, color) = when {
                bateria.cargando -> Icons.Rounded.BatteryChargingFull to Exito
                bateria.nivel <= 15 -> Icons.Rounded.BatteryAlert to Peligro
                else -> Icons.Rounded.BatteryStd to MaterialTheme.colorScheme.onSurfaceVariant
            }
            Icon(icono, contentDescription = "Batería", tint = color, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(4.dp))
            Text("${bateria.nivel}%", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(28.dp))
        }

        Text(hora, style = MaterialTheme.typography.headlineLarge)
    }
}
