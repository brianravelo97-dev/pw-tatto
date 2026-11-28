package com.miauto.app.ui.telefono

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.PersonAdd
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miauto.app.data.PreferenciasRepository
import com.miauto.app.data.modelo.Preferencias
import com.miauto.app.ui.componentes.BotonGrande
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.util.AppsExternas
import com.miauto.app.util.Permisos
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class TelefonoViewModel(repo: PreferenciasRepository) : ViewModel() {
    val preferencias: StateFlow<Preferencias> = repo.preferencias
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preferencias())
}

@Composable
fun TelefonoScreen() {
    val c = contenedor()
    val vm: TelefonoViewModel = viewModel { TelefonoViewModel(c.preferencias) }
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val avisos = LocalAvisos.current

    // Si falta el permiso de llamadas, se pide al primer toque; si se rechaza, se abre el marcador.
    var numeroPendiente by remember { mutableStateOf<String?>(null) }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        numeroPendiente?.let { avisos.resultado(context, AppsExternas.llamar(context, it), "el teléfono") }
        numeroPendiente = null
    }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Surface(
            onClick = { avisos.resultado(context, AppsExternas.abrirMarcador(context), "el marcador") },
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.Dialpad, contentDescription = null, modifier = Modifier.size(80.dp))
                Spacer(Modifier.height(16.dp))
                Text("Abrir marcador", style = MaterialTheme.typography.headlineMedium)
            }
        }

        Column(Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Favoritos", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            prefs.favoritos.forEachIndexed { i, fav ->
                if (fav.vacio) {
                    BotonGrande(
                        texto = "Favorito ${i + 1}",
                        icono = Icons.Rounded.PersonAdd,
                        subtitulo = "Configúralo en Ajustes",
                        onClick = { avisos.mostrar("Agrega el nombre y número en Ajustes > Teléfono.") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    BotonGrande(
                        texto = fav.nombre.ifBlank { fav.numero },
                        icono = Icons.Rounded.Call,
                        subtitulo = fav.numero,
                        destacado = true,
                        onClick = {
                            if (Permisos.llamadas(context)) {
                                avisos.resultado(context, AppsExternas.llamar(context, fav.numero), "el teléfono")
                            } else {
                                numeroPendiente = fav.numero
                                pedirPermiso.launch(Manifest.permission.CALL_PHONE)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
