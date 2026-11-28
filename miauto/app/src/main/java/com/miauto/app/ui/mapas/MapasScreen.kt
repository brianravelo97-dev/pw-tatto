package com.miauto.app.ui.mapas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.miauto.app.data.modelo.Navegador
import com.miauto.app.data.modelo.Preferencias
import com.miauto.app.ui.componentes.FilaGrande
import com.miauto.app.ui.componentes.IconoApp
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.componentes.Tarjeta
import com.miauto.app.ui.componentes.TituloTarjeta
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.ui.componentes.mostrarDireccion
import com.miauto.app.ui.theme.Azul
import com.miauto.app.ui.theme.Celeste
import com.miauto.app.ui.theme.Verde
import com.miauto.app.util.AppsExternas

@Composable
fun MapasScreen() {
    val c = contenedor()
    val prefs by c.preferencias.preferencias.collectAsStateWithLifecycle(Preferencias())
    val context = LocalContext.current
    val avisos = LocalAvisos.current

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Tarjeta(Modifier.weight(1.2f).fillMaxHeight()) {
            TituloTarjeta("Ir directo", Icons.Rounded.NearMe, Verde)
            Spacer(Modifier.height(12.dp))
            FilaGrande(
                titulo = "Casa",
                icono = Icons.Rounded.Home,
                colorIcono = Verde,
                subtitulo = mostrarDireccion(prefs.direccionCasa, "Sin configurar"),
                onClick = { avisos.navegarA(context, prefs.navegador, prefs.direccionCasa, "Casa") },
            )
            Spacer(Modifier.height(10.dp))
            FilaGrande(
                titulo = "Trabajo",
                icono = Icons.Rounded.Work,
                colorIcono = Azul,
                subtitulo = mostrarDireccion(prefs.direccionTrabajo, "Sin configurar"),
                onClick = { avisos.navegarA(context, prefs.navegador, prefs.direccionTrabajo, "Trabajo") },
            )
            Spacer(Modifier.weight(1f))
            Text(
                "Se abrirá con ${prefs.navegador.nombre}. Cámbialo en Ajustes. También puedes decir «Waton, llévame a…».",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Tarjeta(Modifier.weight(1f).fillMaxHeight()) {
            TituloTarjeta("Abrir navegador", Icons.Rounded.Apps, Celeste)
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Navegador.entries.forEach { nav ->
                    Column(
                        Modifier
                            .clickable(role = Role.Button) {
                                avisos.resultado(context, AppsExternas.abrirApp(context, nav.paquete), nav.nombre, nav.paquete)
                            }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        IconoApp(
                            if (nav == Navegador.GOOGLE_MAPS) Icons.Rounded.Map else Icons.Rounded.Explore,
                            if (nav == Navegador.GOOGLE_MAPS) Verde else Celeste,
                            tamano = 84.dp,
                        )
                        Text(nav.nombre, style = MaterialTheme.typography.titleMedium)
                        if (!AppsExternas.instalada(context, nav.paquete)) {
                            Text("No instalada", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
