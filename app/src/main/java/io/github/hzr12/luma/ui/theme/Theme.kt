package io.github.hzr12.luma.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Luma flat palette: ink black, cream white, coral accent. No elevation, no shadows. */
val Ink = Color(0xFF0C0D0C)
val InkRaised = Color(0xFF161816)
val Cream = Color(0xFFF3EFE4)
val CreamDim = Color(0xFFB9B4A6)
val Coral = Color(0xFFFF5B35)
val CoralSoft = Color(0xFF3A2A22)
val Glass = Color(0x1AFFFFFF)

private val LumaColors = darkColorScheme(
    primary = Coral,
    onPrimary = Ink,
    secondary = Cream,
    onSecondary = Ink,
    background = Ink,
    onBackground = Cream,
    surface = InkRaised,
    onSurface = Cream,
    surfaceVariant = Glass,
    onSurfaceVariant = CreamDim,
    outline = CreamDim,
    error = Color(0xFFFF6B5B),
)

@Composable
fun LumaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LumaColors,
        typography = MaterialTheme.typography,
        content = content,
    )
}
