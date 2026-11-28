package com.miauto.app.ui.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miauto.app.data.modelo.AppMensajeria
import com.miauto.app.data.modelo.Favorito
import com.miauto.app.data.modelo.Navegador
import com.miauto.app.services.EstadoVoz
import com.miauto.app.services.VozService
import com.miauto.app.services.voz.FaseAsistente
import com.miauto.app.ui.componentes.LocalAvisos
import com.miauto.app.ui.componentes.contenedor
import com.miauto.app.ui.componentes.rememberPermiso
import com.miauto.app.util.Permisos
import com.miauto.app.util.UbicacionActual

@Composable
fun AjustesScreen() {
    val c = contenedor()
    val context = LocalContext.current
    val vm: AjustesViewModel = viewModel { AjustesViewModel(context.applicationContext, c.preferencias, c.lectorVoz) }
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val voz by vm.estadoVoz.collectAsStateWithLifecycle()
    val dispositivos by vm.dispositivos.collectAsStateWithLifecycle()
    val asistente by c.asistente.estado.collectAsStateWithLifecycle()
    val ultimoOido by c.asistente.ultimoOido.collectAsStateWithLifecycle()
    val permisoBluetooth = rememberPermiso(Permisos::bluetooth)
    val avisos = LocalAvisos.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Seccion("Permisos") { PermisosSeccion() }

        Seccion("Asistente «Waton»") {
            FilaInterruptor("Escuchar «Waton» mientras MiAuto está abierta", prefs.escucharWaton) { escuchar ->
                vm.cambiarEscucharWaton(escuchar)
                if (escuchar) VozService.iniciar(context) else VozService.detener(context)
            }
            Text(
                when (asistente.fase) {
                    FaseAsistente.APAGADO -> asistente.error ?: "Apagado."
                    FaseAsistente.CARGANDO -> "Preparando el reconocimiento de voz…"
                    FaseAsistente.ERROR -> asistente.error ?: "Hubo un problema con el micrófono."
                    else -> "Escuchando. Di «Hola Waton» o «Waton, …» seguido de tu orden."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text("Lo último que escuchó", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        if (ultimoOido.isBlank()) "Aún nada. Habla cerca del teléfono y aparecerá aquí." else "«$ultimoOido»",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "Si al decir «Waton» aquí aparece otra palabra, avísale a quien programa MiAuto para agregarla.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                "Ejemplos: «Waton, siguiente canción» · «Waton, pon música de Los Prisioneros» · «Waton, llama a Mamá» · " +
                    "«Waton, llévame a casa» · «Waton, lee mis mensajes». Para cortar una lectura basta decir «para» o «no leas».",
                style = MaterialTheme.typography.bodyMedium,
            )
            FilledTonalButton(onClick = { c.asistente.activarManual() }) { Text("Hablar ahora") }
        }

        Seccion("Lectura de mensajes") {
            FilaInterruptor("Leer mensajes nuevos en voz alta", prefs.lecturaActiva, vm::cambiarLectura)
            Text(
                "Los mensajes se leen solos apenas llegan. Los correos se anuncian y Waton te pregunta si quieres escucharlos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Apps que se leen", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppMensajeria.entries.forEach { app ->
                    val elegida = app in prefs.appsLeidas
                    FilterChip(
                        selected = elegida,
                        onClick = { vm.alternarApp(app, !elegida) },
                        label = { Text(app.nombre, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = vm::probarVoz, enabled = voz == EstadoVoz.LISTA) { Text("Probar voz") }
                Spacer(Modifier.width(16.dp))
                Text(
                    when (voz) {
                        EstadoVoz.INICIANDO -> "Preparando la voz…"
                        EstadoVoz.LISTA -> "Voz en español lista."
                        EstadoVoz.SIN_IDIOMA -> "Falta la voz en español: Ajustes del teléfono > Texto a voz > instalar datos de voz."
                        EstadoVoz.ERROR -> "El motor de voz no está disponible en este teléfono."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Seccion("Mapas") {
            Text("Navegador para Casa y Trabajo", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Navegador.entries.forEach { nav ->
                    FilterChip(
                        selected = prefs.navegador == nav,
                        onClick = { vm.cambiarNavegador(nav) },
                        label = { Text(nav.nombre, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            var casa by rememberSaveable(prefs.direccionCasa) { mutableStateOf(prefs.direccionCasa) }
            var trabajo by rememberSaveable(prefs.direccionTrabajo) { mutableStateOf(prefs.direccionTrabajo) }
            OutlinedTextField(
                value = casa,
                onValueChange = { casa = it },
                label = { Text("Dirección de Casa") },
                placeholder = { Text("Ej: Av. Providencia 1234, Santiago") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = trabajo,
                onValueChange = { trabajo = it },
                label = { Text("Dirección del Trabajo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Escribe la dirección como la buscarías en Google Maps (calle, número y comuna) o el nombre de un lugar. " +
                    "No hace falta ningún enlace. Si estás en el lugar, usa «Aquí» para guardar tu ubicación exacta.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    vm.guardarDirecciones(casa, trabajo)
                    avisos.mostrar("Direcciones guardadas")
                }) { Text("Guardar direcciones") }
                listOf("Casa", "Trabajo").forEach { lugar ->
                    OutlinedButton(onClick = {
                        if (!Permisos.ubicacion(context)) {
                            avisos.mostrar("Activa la ubicación en Permisos para usar tu posición actual.")
                            return@OutlinedButton
                        }
                        avisos.mostrar("Buscando tu ubicación…")
                        UbicacionActual.obtener(context) { punto ->
                            if (punto == null) {
                                avisos.mostrar("No pude obtener tu ubicación. Revisa que el GPS esté encendido.")
                            } else {
                                if (lugar == "Casa") casa = punto else trabajo = punto
                                vm.guardarDirecciones(if (lugar == "Casa") punto else casa, if (lugar == "Trabajo") punto else trabajo)
                                avisos.mostrar("$lugar guardado con tu ubicación actual")
                            }
                        }
                    }) { Text("Aquí = $lugar") }
                }
            }
        }

        Seccion("Bluetooth del auto") {
            Text(
                "Auto elegido: " + (prefs.autoNombre ?: "ninguno"),
                style = MaterialTheme.typography.titleMedium,
            )
            if (!permisoBluetooth) {
                Text(
                    "Activa el permiso de Bluetooth (arriba, en Permisos) para ver tus dispositivos emparejados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                OutlinedButton(onClick = vm::cargarDispositivos) {
                    Text(if (dispositivos.isEmpty()) "Mostrar dispositivos emparejados" else "Actualizar lista")
                }
                dispositivos.forEach { d ->
                    val elegido = d.direccion == prefs.autoDireccion
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(selected = elegido, role = Role.RadioButton) { vm.elegirAuto(if (elegido) null else d) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = elegido, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(d.nombre, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            FilaInterruptor(
                "Abrir MiAuto al conectarse al auto",
                prefs.abrirAlConectar,
                vm::cambiarAbrirAlConectar,
            )
        }

        Seccion("Favoritos") {
            val campos = remember(prefs.favoritos) {
                prefs.favoritos.map { mutableStateOf(it.nombre) to mutableStateOf(it.numero) }
            }
            campos.forEachIndexed { i, (nombre, numero) ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nombre.value,
                        onValueChange = { nombre.value = it },
                        label = { Text("Nombre ${i + 1}") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = numero.value,
                        onValueChange = { numero.value = it },
                        label = { Text("Número ${i + 1}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Button(onClick = {
                vm.guardarFavoritos(campos.map { (n, t) -> Favorito(n.value, t.value) })
                avisos.mostrar("Favoritos guardados")
            }) { Text("Guardar favoritos") }
        }

        Text(
            "MiAuto 2.0 · uso personal",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(titulo, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            contenido()
        }
    }
}

@Composable
private fun FilaInterruptor(texto: String, activo: Boolean, onCambio: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Switch(checked = activo, onCheckedChange = onCambio)
    }
}
