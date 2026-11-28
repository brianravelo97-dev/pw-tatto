package com.miauto.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val Esquema = darkColorScheme(
    primary = Acento,
    onPrimary = SobreAcento,
    primaryContainer = AcentoContenedor,
    onPrimaryContainer = SobreAcentoContenedor,
    secondary = Acento,
    onSecondary = SobreAcento,
    background = Fondo,
    onBackground = TextoPrincipal,
    surface = Superficie,
    onSurface = TextoPrincipal,
    surfaceVariant = SuperficieAlta,
    onSurfaceVariant = TextoSecundario,
    surfaceContainer = Superficie,
    surfaceContainerHigh = SuperficieAlta,
    surfaceContainerHighest = SuperficieAlta,
    outline = Borde,
    outlineVariant = Borde,
    error = Peligro,
)

/** Tema siempre oscuro: menos brillo y reflejos mientras se conduce. */
@Composable
fun MiAutoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Esquema, typography = TipografiaMiAuto, content = content)
}
