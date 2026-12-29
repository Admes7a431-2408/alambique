package com.example.alambique.ui.installer

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.alambique.R
import com.example.alambique.domain.installer.PackageMetadata
import com.example.alambique.ui.theme.AlambiqueThemeTokens
import java.util.Locale

@Composable
fun InstallerGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.cardLarge)
            .background(colors.surface)
            .border(
                border = BorderStroke(spacing.borderWidth, colors.border),
                shape = shapes.cardLarge,
            ),
    ) {
        content()
    }
}

@Composable
fun ValidationBadge(
    @DrawableRes iconRes: Int,
    label: String,
    emphasizeBorder: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes

    Row(
        modifier = modifier
            .clip(shapes.pill)
            .background(colors.surfaceSubtle)
            .border(
                border = BorderStroke(
                    width = spacing.borderWidth,
                    color = if (emphasizeBorder) colors.focus else colors.border,
                ),
                shape = shapes.pill,
            )
            .padding(horizontal = spacing.sm, vertical = spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(spacing.xxs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PackageSummaryCard(
    metadata: PackageMetadata,
    @DrawableRes statusIconRes: Int,
    statusLabel: String,
    emphasizeStatus: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes

    InstallerGroupedCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(spacing.iconSize)
                    .clip(shapes.medium)
                    .background(colors.surfaceSubtle)
                    .border(
                        border = BorderStroke(spacing.borderWidth, colors.border),
                        shape = shapes.medium,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val icon = metadata.icon
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = stringResource(
                            R.string.icon_app_description,
                            metadata.appName,
                        ),
                        modifier = Modifier
                            .size(spacing.iconSize)
                            .clip(shapes.medium),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_apps_outline),
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(spacing.statusIconSize),
                    )
                }
            }

            Spacer(modifier = Modifier.width(spacing.sm))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = metadata.appName.ifBlank { metadata.fileName },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metadata.packageName.isNotBlank()) {
                    Text(
                        text = metadata.packageName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        text = metadata.fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(spacing.xs))
                ValidationBadge(
                    iconRes = statusIconRes,
                    label = statusLabel,
                    emphasizeBorder = emphasizeStatus,
                )
            }
        }

        CardDivider()

        val versionText = if (!metadata.versionName.isNullOrBlank()) {
            stringResource(R.string.version_format, metadata.versionName, metadata.versionCode)
        } else if (metadata.versionCode > 0L) {
            stringResource(R.string.version_code_only, metadata.versionCode)
        } else {
            stringResource(R.string.installer_value_unknown)
        }

        MetadataRow(
            label = stringResource(R.string.installer_meta_version),
            value = versionText,
        )
        CardDivider()
        MetadataRow(
            label = stringResource(R.string.installer_meta_size),
            value = formatByteSize(metadata.totalSizeBytes),
        )
        CardDivider()
        MetadataRow(
            label = stringResource(R.string.installer_meta_format),
            value = metadata.format.displayName,
        )
        CardDivider()
        val countText = if (metadata.isSplitBundle && metadata.apkCount > 1) {
            stringResource(R.string.installer_meta_apk_count_split, metadata.apkCount)
        } else if (metadata.apkCount > 0) {
            stringResource(R.string.installer_meta_apk_count_single, metadata.apkCount)
        } else {
            stringResource(R.string.installer_value_unknown)
        }
        MetadataRow(
            label = stringResource(R.string.installer_meta_files),
            value = countText,
        )
        if (metadata.minSdkVersion != null) {
            CardDivider()
            MetadataRow(
                label = stringResource(R.string.installer_meta_min_sdk),
                value = "API ${metadata.minSdkVersion}",
            )
        }
    }
}

@Composable
private fun CardDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = AlambiqueThemeTokens.spacing.md),
        thickness = AlambiqueThemeTokens.spacing.borderWidth,
        color = AlambiqueThemeTokens.colors.border,
    )
}

@Composable
private fun MetadataRow(
    label: String,
    value: String,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Spacer(modifier = Modifier.width(spacing.sm))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun formatByteSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.getDefault(), "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.getDefault(), "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.getDefault(), "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}
