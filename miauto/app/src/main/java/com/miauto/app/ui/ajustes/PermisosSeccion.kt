package com.miauto.app.ui.ajustes

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.miauto.app.services.VozService
import com.miauto.app.ui.componentes.rememberPermiso
import com.miauto.app.ui.theme.Verde
import com.miauto.app.util.Permisos

/** Lista de permisos con su explicación y un botón para activar cada uno. */
@Composable
fun PermisosSeccion() {
    val context = LocalContext.current

    val notificaciones = rememberPermiso(Permisos::accesoNotificaciones)
    val bluetooth = rememberPermiso(Permisos::bluetooth)
    val sobreApps = rememberPermiso(Permisos::mostrarSobreApps)
    val avisos = rememberPermiso(Permisos::notificaciones)
    val llamadas = rememberPermiso(Permisos::llamadas)
    val microfono = rememberPermiso(Permisos::microfono)
    val contactos = rememberPermiso(Permisos::contactos)
    val ubicacion = rememberPermiso(Permisos::ubicacion)

    // Si un permiso ya se pidió y se rechazó, Android no vuelve a preguntar: se abre la ficha de la app.
    var pedidos by rememberSaveable { mutableStateOf(setOf<String>()) }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        // Si se acaba de conceder el micrófono, el asistente «Waton» empieza a escuchar.
        if (concedido && Permisos.microfono(context)) VozService.iniciar(context)
    }
    fun pedir(permiso: String?) {
        if (permiso == null) return
        if (permiso in pedidos) Permisos.abrirDetallesApp(context)
        else {
            pedidos = pedidos + permiso
            lanzador.launch(permiso)
        }
    }

    Column {
        FilaPermiso(
            titulo = "Acceso a notificaciones",
            explicacion = "Necesario para leer tus mensajes en voz alta y para ver y controlar la música " +
                "(Spotify, YouTube Music…). MiAuto solo usa las notificaciones de las apps de mensajería que elijas " +
                "y no las envía a ningún lado.\nSi el interruptor aparece bloqueado (Android 13 o superior): " +
                "Ajustes > Apps > MiAuto > menú ⋮ > «Permitir ajustes restringidos», y vuelve a intentarlo.",
            concedido = notificaciones,
            onActivar = { Permisos.abrirAccesoNotificaciones(context) },
        )
        HorizontalDivider()
        FilaPermiso(
            titulo = "Micrófono",
            explicacion = "Para escuchar «Waton» y tus órdenes, y para que «para» o «no leas» detengan la lectura. " +
                "El reconocimiento de «Waton» funciona dentro del teléfono, sin enviar tu voz a internet.",
            concedido = microfono,
            onActivar = { pedir(android.Manifest.permission.RECORD_AUDIO) },
        )
        HorizontalDivider()
        FilaPermiso(
            titulo = "Contactos",
            explicacion = "Para que «Waton, llama a Mamá» encuentre el número en tu agenda. Solo se lee el nombre y el número.",
            concedido = contactos,
            onActivar = { pedir(android.Manifest.permission.READ_CONTACTS) },
        )
        HorizontalDivider()
        FilaPermiso(
            titulo = "Ubicación precisa (GPS)",
            explicacion = "Para mostrar la velocidad del auto en km/h en la barra lateral. La ubicación no se guarda ni se envía a ningún lado.",
            concedido = ubicacion,
            onActivar = { pedir(android.Manifest.permission.ACCESS_FINE_LOCATION) },
        )
        HorizontalDivider()
        FilaPermiso(
            titulo = "Bluetooth (dispositivos cercanos)",
            explicacion = "Para ver la lista de dispositivos emparejados, mostrar a qué estás conectado " +
                "y detectar cuando subes al auto.",
            concedido = bluetooth,
            onActivar = { pedir(Permisos.permisoBluetooth) },
        )
        HorizontalDivider()
        FilaPermiso(
            titulo = "Mostrar sobre otras apps",
            explicacion = "Permite que MiAuto se abra sola cuando el teléfono se conecta al Bluetooth del auto. " +
                "Sin este permiso, verás una notificación para abrirla con un toque.",
            concedido = sobreApps,
            onActivar = { Permisos.abrirMostrarSobreApps(context) },
        )
        HorizontalDivider()
        FilaPermiso(
            titulo = "Notificaciones",
            explicacion = "Para avisarte «Auto conectado» cuando MiAuto no puede abrirse sola.",
            concedido = avisos,
            onActivar = { pedir(Permisos.permisoNotificaciones) },
        )
        HorizontalDivider()
        FilaPermiso(
            titulo = "Llamadas directas",
            explicacion = "Para llamar a tus favoritos con un solo toque. Sin este permiso se abre el marcador " +
                "con el número listo y tú presionas llamar.",
            concedido = llamadas,
            onActivar = { pedir(android.Manifest.permission.CALL_PHONE) },
        )
    }
}

@Composable
private fun FilaPermiso(titulo: String, explicacion: String, concedido: Boolean, onActivar: () -> Unit) {
    Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(explicacion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(20.dp))
        if (concedido) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Verde, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text("Activado", style = MaterialTheme.typography.labelLarge, color = Verde)
            }
        } else {
            Button(onClick = onActivar, modifier = Modifier.heightIn(min = 52.dp)) {
                Text("Activar", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
