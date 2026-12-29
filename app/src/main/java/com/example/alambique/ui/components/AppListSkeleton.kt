package com.example.alambique.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.alambique.R
import com.example.alambique.ui.theme.AlambiqueThemeTokens
import com.example.alambique.ui.theme.rememberReduceMotion

@Composable
fun AppListSkeleton(
    itemCount: Int = 8,
    modifier: Modifier = Modifier,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    val reduceMotion = rememberReduceMotion()
    val loadingDescription = stringResource(R.string.loading_description)

    val pulseAlpha = if (reduceMotion) {
        0.75f
    } else {
        val transition = rememberInfiniteTransition(label = "skeleton_pulse")
        val animated by transition.animateFloat(
            initialValue = 0.5f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "skeleton_alpha",
        )
        animated
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = loadingDescription },
    ) {
        repeat(itemCount) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(pulseAlpha)
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(spacing.iconSize)
                        .clip(shapes.small)
                        .background(colors.surfaceSubtle),
                )
                Spacer(modifier = Modifier.width(spacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(14.dp)
                            .clip(shapes.small)
                            .background(colors.surfaceSubtle),
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(10.dp)
                            .clip(shapes.small)
                            .background(colors.surfaceSubtle),
                    )
                    Spacer(modifier = Modifier.height(spacing.xxs))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.30f)
                            .height(10.dp)
                            .clip(shapes.small)
                            .background(colors.surfaceSubtle),
                    )
                }
            }
            if (index < itemCount - 1) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = spacing.md + spacing.iconSize + spacing.sm),
                    thickness = spacing.borderWidth,
                    color = colors.border,
                )
            }
        }
    }
}
