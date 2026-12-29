package com.example.alambique.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.alambique.R
import com.example.alambique.domain.model.InstalledApp
import com.example.alambique.ui.theme.AlambiqueThemeTokens

@Composable
fun AppListItem(
    app: InstalledApp,
    isExtracting: Boolean,
    enabled: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    var isFocused by remember { mutableStateOf(false) }

    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName) {
        value = loadIcon(app.packageName)
    }

    val baseVersionText = app.versionName
        ?.trim()
        ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        ?.let { stringResource(R.string.version_format, it, app.versionCode) }
        ?: stringResource(R.string.version_code_only, app.versionCode)
    val versionText = if (app.isSplitApk) {
        stringResource(R.string.version_with_split, baseVersionText, app.apkCount)
    } else {
        baseVersionText
    }

    val rowAlpha = if (enabled || isExtracting) 1f else 0.6f
    val extractingDescription = stringResource(R.string.extracting_description, app.name)
    val iconDescription = stringResource(R.string.icon_app_description, app.name)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget)
            .alpha(rowAlpha)
            .then(
                if (isFocused) {
                    Modifier.border(
                        border = BorderStroke(spacing.focusBorderWidth, colors.focus),
                        shape = shapes.small,
                    )
                } else {
                    Modifier
                },
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(spacing.iconSize)
                .clip(shapes.small)
                .background(colors.surfaceSubtle)
                .border(
                    border = BorderStroke(spacing.borderWidth, colors.border),
                    shape = shapes.small,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val loadedIcon = icon
            if (loadedIcon != null) {
                Image(
                    bitmap = loadedIcon,
                    contentDescription = iconDescription,
                    modifier = Modifier
                        .size(spacing.iconSize)
                        .clip(shapes.small),
                )
            }
        }

        Spacer(modifier = Modifier.width(spacing.sm))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.name,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(spacing.xxs / 2))
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = versionText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isExtracting) {
            Spacer(modifier = Modifier.width(spacing.sm))
            CircularProgressIndicator(
                modifier = Modifier
                    .size(spacing.statusIconSize)
                    .semantics { contentDescription = extractingDescription },
                strokeWidth = 2.dp,
                color = colors.actionPrimary,
                trackColor = colors.border,
            )
        }
    }
}
