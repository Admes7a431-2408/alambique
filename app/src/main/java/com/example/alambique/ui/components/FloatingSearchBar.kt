package com.example.alambique.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.alambique.R
import com.example.alambique.ui.theme.AlambiqueThemeTokens
import com.example.alambique.ui.theme.rememberReduceMotion

@Composable
fun FloatingSearchBar(
    isOpen: Boolean,
    query: String,
    onOpen: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    val reduceMotion = rememberReduceMotion()
    val duration = if (reduceMotion) 0 else 180

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = spacing.md, vertical = spacing.md),
        contentAlignment = Alignment.BottomEnd,
    ) {
        AnimatedContent(
            targetState = isOpen,
            contentAlignment = Alignment.CenterEnd,
            transitionSpec = {
                (fadeIn(tween(duration)) + expandHorizontally(tween(duration), expandFrom = Alignment.End))
                    .togetherWith(
                        fadeOut(tween(if (reduceMotion) 0 else 140)) +
                            shrinkHorizontally(tween(if (reduceMotion) 0 else 160), shrinkTowards = Alignment.End),
                    )
            },
            label = "search_morph",
        ) { searchExpanded ->
            if (!searchExpanded) {
                val openDesc = stringResource(R.string.search_open)
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(shapes.pill)
                        .background(colors.actionPrimary)
                        .border(
                            border = BorderStroke(spacing.borderWidth, colors.border),
                            shape = shapes.pill,
                        )
                        .clickable(
                            role = Role.Button,
                            onClick = onOpen,
                        )
                        .semantics { contentDescription = openDesc },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = colors.onActionPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            } else {
                val focusRequester = remember { FocusRequester() }
                val keyboardController = LocalSoftwareKeyboardController.current

                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(shapes.pill)
                        .background(colors.surface)
                        .border(
                            border = BorderStroke(spacing.borderWidth, colors.focus),
                            shape = shapes.pill,
                        )
                        .padding(start = spacing.md, end = spacing.xxs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(spacing.statusIconSize),
                    )
                    Spacer(modifier = Modifier.width(spacing.sm))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textPrimary,
                            ),
                            cursorBrush = SolidColor(colors.actionPrimary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { keyboardController?.hide() },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    IconButton(
                        onClick = {
                            if (query.isNotEmpty()) {
                                onQueryChange("")
                            } else {
                                keyboardController?.hide()
                                onClose()
                            }
                        },
                        modifier = Modifier.size(spacing.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(
                                if (query.isNotEmpty()) R.string.search_clear else R.string.search_close,
                            ),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(spacing.statusIconSize),
                        )
                    }
                }
            }
        }
    }
}
