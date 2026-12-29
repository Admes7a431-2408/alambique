package com.example.alambique.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Escala de espaciado base 4 dp */
@Immutable
data class AlambiqueSpacingTokens(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val borderWidth: Dp = 1.dp,
    val focusBorderWidth: Dp = 2.dp,
    val minTouchTarget: Dp = 48.dp,
    val iconSize: Dp = 44.dp,
    val statusIconSize: Dp = 20.dp,
    val emptyIconSize: Dp = 32.dp,
)

val AlambiqueSpacing = AlambiqueSpacingTokens()
