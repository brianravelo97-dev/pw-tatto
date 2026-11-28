package com.miauto.app.ui.telefono

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.miauto.app.data.modelo.Preferencias
import com.miauto.app.ui.componentes.Avatar
import com.miauto.app.ui.componentes.IconoApp
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.componentes.Tarjeta
import com.miauto.app.ui.componentes.TituloTarjeta
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.ui.theme.Amarillo
import com.miauto.app.ui.theme.Naranja
import com.miauto.app.ui.theme.Superficie3
import com.miauto.app.ui.theme.Verde
import com.miauto.app.util.AppsExternas
import com.miauto.app.util.Permisos

@Composable
fun TelefonoScreen() {
    val c = contenedor()
    val prefs by c.preferencias.preferencias.collectAsStateWithLifecycle(Preferencias())
    val context = LocalContext.current
    val avisos = LocalAvisos.current

    // Si falta el permiso de llamadas se pide al primer toque; si se rechaza, se abre el marcador con el número.
    var numeroPendiente by remember { mutableStateOf<String?>(null) }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        numeroPendiente?.let { numero -> avisos.resultado(context, AppsExternas.llamar(context, numero), "el teléfono") }
        numeroPendiente = null
    }
    fun llamar(numero: String) {
        if (Permisos.llamadas(context)) {
            avisos.resultado(context, AppsExternas.llamar(context, numero), "el teléfono")
        } else {
            numeroPendiente = numero
            pedirPermiso.launch(Manifest.permission.CALL_PHONE)
        }
    }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Tarjeta(Modifier.weight(1.4f).fillMaxHeight()) {
            TituloTarjeta("Favoritos", Icons.Rounded.Star, Amarillo)
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                prefs.favoritos.forEach { fav ->
                    Column(
                        Modifier
                            .clickable(role = Role.Button) {
                                if (fav.vacio) avisos.mostrar("Agrega el nombre y número en Ajustes > Favoritos.") else llamar(fav.numero)
                            }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (fav.vacio) {
                            Surface(shape = CircleShape, color = Color.Transparent, border = BorderStroke(2.dp, Superficie3), modifier = Modifier.size(88.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                                }
                            }
                            Text("Agregar", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Avatar(fav.nombre.ifBlank { fav.numero }, tamano = 88.dp)
                            Text(
                                fav.nombre.ifBlank { fav.numero },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(120.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }
            }
            Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = Naranja, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Di «Waton, llama a Mamá»", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AccesoTelefono("Teclado", Icons.Rounded.Dialpad, Verde, Modifier.weight(1f)) {
                avisos.resultado(context, AppsExternas.abrirMarcador(context), "el marcador")
            }
            AccesoTelefono("Recientes", Icons.Rounded.History, Superficie3, Modifier.weight(1f)) {
                avisos.resultado(context, AppsExternas.abrirRecientes(context), "el historial de llamadas")
            }
        }
    }
}

@Composable
private fun AccesoTelefono(texto: String, icono: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Tarjeta(modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
            IconoApp(icono, color, tamano = 64.dp)
            Text(texto, style = MaterialTheme.typography.titleLarge)
        }
    }
}
