package com.miauto.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val Esquema = darkColorScheme(
    primary = Naranja,
    onPrimary = SobreNaranja,
    primaryContainer = NaranjaSuave,
    onPrimaryContainer = Naranja,
    secondary = Naranja,
    onSecondary = SobreNaranja,
    secondaryContainer = Superficie3,
    onSecondaryContainer = Texto1,
    background = Fondo,
    onBackground = Texto1,
    surface = Superficie,
    onSurface = Texto1,
    surfaceVariant = Superficie2,
    onSurfaceVariant = Texto2,
    surfaceContainerLowest = FondoDock,
    surfaceContainerLow = Superficie,
    surfaceContainer = Superficie,
    surfaceContainerHigh = Superficie2,
    surfaceContainerHighest = Superficie3,
    outline = Superficie3,
    outlineVariant = Superficie2,
    error = Rojo,
)

/** Tema siempre oscuro, sobrio, con el naranja de MiAuto como único acento. */
@Composable
fun MiAutoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Esquema, typography = TipografiaMiAuto, content = content)
}
