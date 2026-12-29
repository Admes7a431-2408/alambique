package com.example.alambique.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

@Immutable
data class AlambiqueShapeTokens(
    val small: RoundedCornerShape = RoundedCornerShape(8.dp),
    val medium: RoundedCornerShape = RoundedCornerShape(12.dp),
    val cardLarge: RoundedCornerShape = RoundedCornerShape(22.dp),
    val pill: RoundedCornerShape = CircleShape,
)

val AlambiqueShapes = AlambiqueShapeTokens()

internal val MaterialAlambiqueShapes = Shapes(
    small = AlambiqueShapes.small,
    medium = AlambiqueShapes.medium,
    large = AlambiqueShapes.cardLarge,
)
