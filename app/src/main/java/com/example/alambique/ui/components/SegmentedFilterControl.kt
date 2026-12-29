package com.example.alambique.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.example.alambique.R
import com.example.alambique.domain.model.AppFilter
import com.example.alambique.ui.theme.AlambiqueThemeTokens
import com.example.alambique.ui.theme.rememberReduceMotion

@Composable
fun SegmentedFilterControl(
    selectedFilter: AppFilter,
    onFilterSelected: (AppFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    val reduceMotion = rememberReduceMotion()
    val duration = if (reduceMotion) 0 else 150
    val groupDescription = stringResource(R.string.filter_section_description)

    val options = listOf(
        AppFilter.USER to stringResource(R.string.filter_user),
        AppFilter.SYSTEM to stringResource(R.string.filter_system),
    )

    Row(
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
            .semantics { contentDescription = groupDescription },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { (filter, label) ->
            val isSelected = selectedFilter == filter
            var isFocused by remember { mutableStateOf(false) }

            val containerColor by animateColorAsState(
                targetValue = if (isSelected) colors.surface else colors.surfaceSubtle,
                animationSpec = tween(durationMillis = duration),
                label = "filter_container",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                animationSpec = tween(durationMillis = duration),
                label = "filter_text",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = spacing.minTouchTarget)
                    .clip(shapes.pill)
                    .background(containerColor)
                    .then(
                        when {
                            isFocused -> Modifier.border(
                                width = spacing.focusBorderWidth,
                                color = colors.focus,
                                shape = shapes.pill,
                            )

                            isSelected -> Modifier.border(
                                width = spacing.borderWidth,
                                color = colors.border,
                                shape = shapes.pill,
                            )

                            else -> Modifier
                        },
                    )
                    .onFocusChanged { isFocused = it.isFocused }
                    .clickable(
                        role = Role.Tab,
                        onClick = { onFilterSelected(filter) },
                    )
                    .semantics { selected = isSelected }
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
