package com.example.alambique.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Tokens semánticos propios de Alambique (paleta neutra monocromática, sin #000000 ni #FFFFFF).
 *
 * Ajuste de accesibilidad WCAG 2.1 AA (contraste mínimo 4.5:1):
 * - Tema claro `textMuted`: ajustado de #7A7772 (3.99:1 sobre canvas / 3.71:1 sobre surfaceSubtle)
 *   a #6C6964 (4.89:1 sobre canvas, 5.19:1 sobre surface, 4.55:1 sobre surfaceSubtle).
 * - Tema oscuro `textMuted`: ajustado de #8D8A84 (4.01:1 sobre surfaceSubtle)
 *   a #97948E (5.65:1 sobre canvas, 5.15:1 sobre surface, 4.57:1 sobre surfaceSubtle).
 */
@Immutable
data class AlambiqueColors(
    val canvas: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val actionPrimary: Color,
    val onActionPrimary: Color,
    val focus: Color,
)

val LightAlambiqueColors = AlambiqueColors(
    canvas = Color(0xFFF4F2EE),
    surface = Color(0xFFFAF9F6),
    surfaceSubtle = Color(0xFFECEAE5),
    border = Color(0xFFD9D6D0),
    textPrimary = Color(0xFF1F1F1E),
    textSecondary = Color(0xFF55534F),
    textMuted = Color(0xFF6C6964),
    actionPrimary = Color(0xFF2B2B2A),
    onActionPrimary = Color(0xFFF4F2EE),
    focus = Color(0xFF4A4A48),
)

val DarkAlambiqueColors = AlambiqueColors(
    canvas = Color(0xFF1C1C1B),
    surface = Color(0xFF242423),
    surfaceSubtle = Color(0xFF2D2D2B),
    border = Color(0xFF3A3A38),
    textPrimary = Color(0xFFECEAE5),
    textSecondary = Color(0xFFB5B2AC),
    textMuted = Color(0xFF97948E),
    actionPrimary = Color(0xFFE6E3DD),
    onActionPrimary = Color(0xFF1C1C1B),
    focus = Color(0xFFC9C6C0),
)

val LocalAlambiqueColors = staticCompositionLocalOf { LightAlambiqueColors }

internal fun AlambiqueColors.toLightColorScheme(): ColorScheme = lightColorScheme(
    primary = actionPrimary,
    onPrimary = onActionPrimary,
    primaryContainer = surfaceSubtle,
    onPrimaryContainer = textPrimary,
    secondary = focus,
    onSecondary = canvas,
    secondaryContainer = surfaceSubtle,
    onSecondaryContainer = textPrimary,
    background = canvas,
    onBackground = textPrimary,
    surface = surface,
    onSurface = textPrimary,
    surfaceVariant = surfaceSubtle,
    onSurfaceVariant = textSecondary,
    outline = border,
    outlineVariant = border,
    error = actionPrimary,
    onError = onActionPrimary,
    errorContainer = surfaceSubtle,
    onErrorContainer = textPrimary,
    inverseSurface = actionPrimary,
    inverseOnSurface = onActionPrimary,
)

internal fun AlambiqueColors.toDarkColorScheme(): ColorScheme = darkColorScheme(
    primary = actionPrimary,
    onPrimary = onActionPrimary,
    primaryContainer = surfaceSubtle,
    onPrimaryContainer = textPrimary,
    secondary = focus,
    onSecondary = canvas,
    secondaryContainer = surfaceSubtle,
    onSecondaryContainer = textPrimary,
    background = canvas,
    onBackground = textPrimary,
    surface = surface,
    onSurface = textPrimary,
    surfaceVariant = surfaceSubtle,
    onSurfaceVariant = textSecondary,
    outline = border,
    outlineVariant = border,
    error = actionPrimary,
    onError = onActionPrimary,
    errorContainer = surfaceSubtle,
    onErrorContainer = textPrimary,
    inverseSurface = actionPrimary,
    inverseOnSurface = onActionPrimary,
)
