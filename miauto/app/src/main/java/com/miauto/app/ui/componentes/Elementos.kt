package com.miauto.app.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miauto.app.data.modelo.AppMensajeria
import com.miauto.app.ui.theme.ColorCorreo
import com.miauto.app.ui.theme.ColorSms
import com.miauto.app.ui.theme.ColorTeams
import com.miauto.app.ui.theme.ColorTelegram
import com.miauto.app.ui.theme.ColorWhatsApp
import com.miauto.app.ui.theme.ColoresAvatar
import kotlin.math.absoluteValue

/** Tarjeta base: superficie gris con esquinas redondeadas. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    relleno: Dp = 18.dp,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val forma = RoundedCornerShape(22.dp)
    if (onClick != null) {
        Surface(onClick = onClick, shape = forma, color = MaterialTheme.colorScheme.surface, modifier = modifier) {
            Column(Modifier.padding(relleno), content = contenido)
        }
    } else {
        Surface(shape = forma, color = MaterialTheme.colorScheme.surface, modifier = modifier) {
            Column(Modifier.padding(relleno), content = contenido)
        }
    }
}

/** Título pequeño de tarjeta con ícono de color. */
@Composable
fun TituloTarjeta(texto: String, icono: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Ícono cuadrado de color, como los de una pantalla de auto. */
@Composable
fun IconoApp(icono: ImageVector, color: Color, modifier: Modifier = Modifier, tamano: Dp = 56.dp) {
    Box(
        modifier.size(tamano).clip(RoundedCornerShape(tamano * 0.29f)).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icono, contentDescription = null, tint = Color.White, modifier = Modifier.size(tamano * 0.54f))
    }
}

/** Fila grande con ícono, título y subtítulo (destinos, ajustes…). */
@Composable
fun FilaGrande(
    titulo: String,
    icono: ImageVector,
    colorIcono: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    final: @Composable (() -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.fillMaxWidth().heightIn(min = 72.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconoApp(icono, colorIcono, tamano = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (subtitulo != null) {
                    Text(
                        subtitulo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            final?.invoke()
        }
    }
}

/** Círculo con la inicial del nombre; opcionalmente con el ícono de la app en una esquina. */
@Composable
fun Avatar(nombre: String, tamano: Dp = 48.dp, app: AppMensajeria? = null, modifier: Modifier = Modifier) {
    val color = ColoresAvatar[nombre.hashCode().absoluteValue % ColoresAvatar.size]
    Box(modifier.size(tamano)) {
        Box(Modifier.size(tamano).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Text(
                nombre.trim().take(1).uppercase().ifEmpty { "?" },
                color = Color.White,
                fontSize = (tamano.value * 0.4f).sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (app != null) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp)
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(app.color()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(app.icono(), contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            }
        }
    }
}

/** Globo rojo con un número. */
@Composable
fun Contador(numero: Int, color: Color, modifier: Modifier = Modifier, colorTexto: Color = Color.White) {
    Box(
        modifier.heightIn(min = 22.dp).clip(RoundedCornerShape(11.dp)).background(color).padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (numero > 99) "99+" else "$numero", color = colorTexto, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Punto(color: Color = MaterialTheme.colorScheme.primary) {
    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
}

fun AppMensajeria.color(): Color = when (this) {
    AppMensajeria.WHATSAPP -> ColorWhatsApp
    AppMensajeria.TEAMS -> ColorTeams
    AppMensajeria.CORREO -> ColorCorreo
    AppMensajeria.SMS -> ColorSms
    AppMensajeria.TELEGRAM -> ColorTelegram
}

fun AppMensajeria.icono(): ImageVector = when (this) {
    AppMensajeria.WHATSAPP -> Icons.Rounded.ChatBubble
    AppMensajeria.TEAMS -> Icons.Rounded.Groups
    AppMensajeria.CORREO -> Icons.Rounded.Mail
    AppMensajeria.SMS -> Icons.Rounded.Sms
    AppMensajeria.TELEGRAM -> Icons.Rounded.Forum
}

/** Separación estándar entre bloques. */
val Espacio = Arrangement.spacedBy(16.dp)
