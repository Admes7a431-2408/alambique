package com.example.alambique.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Tema provisional en escala de grises (sin negro puro #000000)
private val GrayscaleDarkColors = darkColorScheme(
    primary = Color(0xFFD6D6D6),
    onPrimary = Color(0xFF1F1F1F),
    primaryContainer = Color(0xFF3A3A3A),
    onPrimaryContainer = Color(0xFFECECEC),
    secondary = Color(0xFFBABABA),
    onSecondary = Color(0xFF212121),
    secondaryContainer = Color(0xFF343434),
    onSecondaryContainer = Color(0xFFE0E0E0),
    background = Color(0xFF1A1A1A),
    onBackground = Color(0xFFE6E6E6),
    surface = Color(0xFF202020),
    onSurface = Color(0xFFE6E6E6),
    surfaceVariant = Color(0xFF2D2D2D),
    onSurfaceVariant = Color(0xFFB5B5B5),
    outline = Color(0xFF525252),
    outlineVariant = Color(0xFF363636),
    error = Color(0xFFD0D0D0),
    onError = Color(0xFF262626),
)

private val GrayscaleLightColors = lightColorScheme(
    primary = Color(0xFF363636),
    onPrimary = Color(0xFFF5F5F5),
    primaryContainer = Color(0xFFDCDCDC),
    onPrimaryContainer = Color(0xFF1F1F1F),
    secondary = Color(0xFF525252),
    onSecondary = Color(0xFFF5F5F5),
    secondaryContainer = Color(0xFFE4E4E4),
    onSecondaryContainer = Color(0xFF262626),
    background = Color(0xFFF2F2F2),
    onBackground = Color(0xFF222222),
    surface = Color(0xFFF6F6F6),
    onSurface = Color(0xFF222222),
    surfaceVariant = Color(0xFFE6E6E6),
    onSurfaceVariant = Color(0xFF595959),
    outline = Color(0xFFB0B0B0),
    outlineVariant = Color(0xFFD4D4D4),
    error = Color(0xFF424242),
    onError = Color(0xFFF5F5F5),
)

@Composable
fun AlambiqueTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) GrayscaleDarkColors else GrayscaleLightColors
    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
