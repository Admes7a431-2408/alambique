package com.example.alambique.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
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
fun AlambiqueTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Paleta neutra fija: no usa colores dinámicos (Material You)
    val tokens = if (darkTheme) DarkAlambiqueColors else LightAlambiqueColors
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
