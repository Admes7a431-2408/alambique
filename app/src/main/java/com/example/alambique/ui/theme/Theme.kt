package com.example.alambique.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

object AlambiqueThemeTokens {
    val colors: AlambiqueColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAlambiqueColors.current

    val spacing: AlambiqueSpacingTokens = AlambiqueSpacing
    val shapes: AlambiqueShapeTokens = AlambiqueShapes
}

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
private fun animateTokenColor(target: Color, durationMillis: Int, label: String): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = durationMillis),
        label = label,
    )
    return animated
}

@Composable
fun AlambiqueTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Paleta neutra fija: no usa colores dinámicos (Material You)
    val target = if (darkTheme) DarkAlambiqueColors else LightAlambiqueColors
    val reduceMotion = rememberReduceMotion()
    val duration = if (reduceMotion) 0 else 220

    val tokens = AlambiqueColors(
        canvas = animateTokenColor(target.canvas, duration, "token_canvas"),
        surface = animateTokenColor(target.surface, duration, "token_surface"),
        surfaceSubtle = animateTokenColor(target.surfaceSubtle, duration, "token_surface_subtle"),
        border = animateTokenColor(target.border, duration, "token_border"),
        textPrimary = animateTokenColor(target.textPrimary, duration, "token_text_primary"),
        textSecondary = animateTokenColor(target.textSecondary, duration, "token_text_secondary"),
        textMuted = animateTokenColor(target.textMuted, duration, "token_text_muted"),
        actionPrimary = animateTokenColor(target.actionPrimary, duration, "token_action_primary"),
        onActionPrimary = animateTokenColor(target.onActionPrimary, duration, "token_on_action_primary"),
        focus = animateTokenColor(target.focus, duration, "token_focus"),
    )

    val colorScheme = if (darkTheme) {
        tokens.toDarkColorScheme()
    } else {
        tokens.toLightColorScheme()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalAlambiqueColors provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AlambiqueTypography,
            shapes = MaterialAlambiqueShapes,
            content = content,
        )
    }
}
