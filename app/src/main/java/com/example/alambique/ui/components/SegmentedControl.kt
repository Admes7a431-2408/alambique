package com.example.alambique.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.alambique.ui.theme.AlambiqueThemeTokens
import com.example.alambique.ui.theme.rememberReduceMotion

@Composable
fun <T> SegmentedControl(
    options: List<Pair<T, String>>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    groupContentDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    val reduceMotion = rememberReduceMotion()
    val colorDuration = if (reduceMotion) 0 else 160
    val selectedIndex = options.indexOfFirst { it.first == selectedOption }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.pill)
            .background(colors.surfaceSubtle)
            .border(
                border = BorderStroke(spacing.borderWidth, colors.border),
                shape = shapes.pill,
            )
            .padding(spacing.xxs)
            .selectableGroup()
            .semantics { contentDescription = groupContentDescription },
    ) {
        val segmentWidth = if (options.isNotEmpty()) maxWidth / options.size else maxWidth
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = if (reduceMotion) {
                snap()
            } else {
                spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMediumLow,
                )
            },
            label = "segment_indicator_offset",
        )

        // Píldora activa deslizante
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .height(spacing.minTouchTarget)
                .clip(shapes.pill)
                .background(colors.actionPrimary),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { (option, label) ->
                val isSelected = selectedOption == option
                var isFocused by remember { mutableStateOf(false) }

                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onActionPrimary else colors.textSecondary,
                    animationSpec = tween(durationMillis = colorDuration),
                    label = "segment_text",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = spacing.minTouchTarget)
                        .clip(shapes.pill)
                        .then(
                            if (isFocused) {
                                Modifier.border(
                                    width = spacing.focusBorderWidth,
                                    color = colors.focus,
                                    shape = shapes.pill,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .onFocusChanged { isFocused = it.isFocused }
                        .clickable(
                            role = Role.Tab,
                            onClick = { onOptionSelected(option) },
                        )
                        .semantics { selected = isSelected }
                        .padding(horizontal = spacing.sm, vertical = spacing.xs),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
