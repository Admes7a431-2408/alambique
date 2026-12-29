package com.example.alambique.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.alambique.R
import com.example.alambique.ui.FeedbackKind
import com.example.alambique.ui.theme.AlambiqueThemeTokens

@Composable
fun AlambiqueSnackbar(
    data: SnackbarData,
    kind: FeedbackKind,
    modifier: Modifier = Modifier,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes

    val (iconRes, iconDescRes) = when (kind) {
        FeedbackKind.SUCCESS -> R.drawable.ic_check_circle to R.string.icon_feedback_success
        FeedbackKind.ERROR -> R.drawable.ic_error_outline to R.string.icon_feedback_error
        FeedbackKind.INFO -> R.drawable.ic_info_outline to R.string.icon_feedback_info
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.md, vertical = spacing.sm)
            .clip(shapes.medium)
            .background(colors.actionPrimary)
            .border(
                border = BorderStroke(spacing.borderWidth, colors.border),
                shape = shapes.medium,
            )
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = stringResource(iconDescRes),
            tint = colors.onActionPrimary,
            modifier = Modifier.size(spacing.statusIconSize),
        )
        Spacer(modifier = Modifier.width(spacing.sm))
        Text(
            text = data.visuals.message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onActionPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}
