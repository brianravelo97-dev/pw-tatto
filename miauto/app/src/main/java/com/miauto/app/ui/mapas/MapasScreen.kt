package com.miauto.app.ui.mapas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miauto.app.data.modelo.Navegador
import com.miauto.app.ui.componentes.BotonGrande
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.util.AppsExternas

@Composable
fun MapasScreen() {
    val c = contenedor()
    val vm: MapasViewModel = viewModel { MapasViewModel(c.preferencias) }
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val avisos = LocalAvisos.current

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Abrir navegador", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Navegador.entries.forEach { nav ->
                BotonGrande(
                    texto = nav.nombre,
                    icono = if (nav == Navegador.GOOGLE_MAPS) Icons.Rounded.Map else Icons.Rounded.Navigation,
                    subtitulo = if (AppsExternas.instalada(context, nav.paquete)) "Abrir la app" else "No instalada",
                    onClick = { avisos.resultado(context, AppsExternas.abrirApp(context, nav.paquete), nav.nombre, nav.paquete) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Ir directo", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            BotonGrande(
                texto = "Casa",
                icono = Icons.Rounded.Home,
                subtitulo = prefs.direccionCasa.ifBlank { "Sin configurar" },
                destacado = true,
                onClick = { avisos.navegarA(context, prefs.navegador, prefs.direccionCasa, "Casa") },
                modifier = Modifier.fillMaxWidth(),
            )
            BotonGrande(
                texto = "Trabajo",
                icono = Icons.Rounded.Work,
                subtitulo = prefs.direccionTrabajo.ifBlank { "Sin configurar" },
                destacado = true,
                onClick = { avisos.navegarA(context, prefs.navegador, prefs.direccionTrabajo, "Trabajo") },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Se abrirá con ${prefs.navegador.nombre}. Puedes cambiarlo en Ajustes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
