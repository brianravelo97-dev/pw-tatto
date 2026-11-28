package com.miauto.app.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miauto.app.R
import com.miauto.app.ui.theme.Fondo
import com.miauto.app.ui.theme.Naranja
import com.miauto.app.ui.theme.Texto2
import java.time.LocalTime

/**
 * Pantalla con el logo animado (volante de MiAuto).
 * - Bienvenida: el volante entra girando y se endereza.
 * - Despedida: el volante gira y se desvanece.
 */
@Composable
fun PantallaLogo(texto: String, despedida: Boolean, modifier: Modifier = Modifier) {
    val escala = remember { Animatable(if (despedida) 1f else 0.55f) }
    val giro = remember { Animatable(if (despedida) 0f else -90f) }
    val opacidad = remember { Animatable(if (despedida) 1f else 0f) }

    LaunchedEffect(despedida) {
        if (!despedida) {
            opacidad.animateTo(1f, tween(450))
        }
    }
    LaunchedEffect(despedida) {
        if (despedida) {
            giro.animateTo(120f, tween(1_800, easing = FastOutSlowInEasing))
        } else {
            giro.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
        }
    }
    LaunchedEffect(despedida) {
        if (despedida) {
            escala.animateTo(0.8f, tween(1_400))
            opacidad.animateTo(0f, tween(500))
        } else {
            escala.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
        }
    }

    Box(modifier.fillMaxSize().background(Fondo), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp).graphicsLayer { alpha = opacidad.value },
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "Logo de MiAuto",
                modifier = Modifier
                    .size(190.dp)
                    .graphicsLayer {
                        scaleX = escala.value
                        scaleY = escala.value
                        rotationZ = giro.value
                    },
            )
            Text(
                buildString { append("Mi"); append("Auto") },
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                texto,
                style = MaterialTheme.typography.titleLarge,
                color = if (despedida) Texto2 else Naranja,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** «Buenos días / Buenas tardes / Buenas noches, waton de mi vida». */
fun saludoSegunHora(hora: Int = LocalTime.now().hour): String = when (hora) {
    in 5..11 -> "¡Buenos días, waton de mi vida!"
    in 12..19 -> "¡Buenas tardes, waton de mi vida!"
    else -> "¡Buenas noches, waton de mi vida!"
}

/** Despedida corta según la hora: «¡Buenas noches, waton!». */
fun despedidaSegunHora(hora: Int = LocalTime.now().hour): String = when (hora) {
    in 5..11 -> "¡Buenos días, waton!"
    in 12..19 -> "¡Buenas tardes, waton!"
    else -> "¡Buenas noches, waton!"
}
