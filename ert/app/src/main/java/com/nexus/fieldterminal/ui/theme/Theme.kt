package com.nexus.fieldterminal.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Paleta estilo terminal policial: azul marino, dorado y cian. */
object ErtColors {
    val Navy = Color(0xFF00023F)
    val NavyLight = Color(0xFF0A1470)
    val Gold = Color(0xFFF2B705)
    val Cyan = Color(0xFF1B9AE0)
    val White = Color(0xFFFFFFFF)
    val Dim = Color(0xFF7F93C9)
    val Ok = Color(0xFF4ADE80)
    val Warning = Color(0xFFEAB308)
    val Error = Color(0xFFFF5A4D)
}

private val Scheme = darkColorScheme(
    primary = ErtColors.Gold, secondary = ErtColors.Cyan,
    background = ErtColors.Navy, surface = ErtColors.NavyLight,
    onPrimary = Color.Black, onBackground = ErtColors.White, onSurface = ErtColors.White
)

@Composable
fun ErtTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Scheme, content = content)
