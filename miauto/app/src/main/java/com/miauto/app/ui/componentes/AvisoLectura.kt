package com.miauto.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miauto.app.data.modelo.Mensaje
import com.miauto.app.ui.theme.Naranja
import com.miauto.app.ui.theme.Superficie3

/** Aviso superior mientras se lee un mensaje, con botón para detener. */
@Composable
fun AvisoLectura(mensaje: Mensaje?, onDetener: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = mensaje != null,
        enter = slideInVertically { -it },
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier,
    ) {
        val m = mensaje ?: return@AnimatedVisibility
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF22252A),
            border = BorderStroke(1.dp, Superficie3),
            shadowElevation = 10.dp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(),
        ) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(m.remitente, tamano = 52.dp, app = m.app)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = Naranja, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Leyendo · ${m.origen ?: m.app.nombre}", style = MaterialTheme.typography.labelMedium, color = Naranja)
                    }
                    Text(m.remitente, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(m.texto, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Di «para» o «no leas» para detener",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Button(onClick = onDetener, modifier = Modifier.height(52.dp)) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Detener", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
