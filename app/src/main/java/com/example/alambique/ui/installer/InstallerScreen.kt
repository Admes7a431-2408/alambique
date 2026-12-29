package com.example.alambique.ui.installer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.alambique.R
import com.example.alambique.ui.components.StatusBanner
import com.example.alambique.ui.theme.AlambiqueThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallerScreen(
    uiState: InstallerUiState,
    onBack: () -> Unit,
    onPickFile: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onInstallClick: () -> Unit,
    onCancelInstall: () -> Unit,
    onReset: () -> Unit,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.installer_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.settings_back),
                            tint = colors.textPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    scrolledContainerColor = colors.surface,
                ),
            )
        },
        containerColor = colors.canvas,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            HorizontalDivider(thickness = spacing.borderWidth, color = colors.border)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                when (val phase = uiState.phase) {
                    InstallerPhase.Idle -> {
                        InstallerGroupedCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.lg),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(shapes.pill)
                                        .background(colors.surfaceSubtle)
                                        .border(
                                            border = BorderStroke(spacing.borderWidth, colors.border),
                                            shape = shapes.pill,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_install_outline),
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(spacing.emptyIconSize),
                                    )
                                }
                                Spacer(modifier = Modifier.height(spacing.md))
                                Text(
                                    text = stringResource(R.string.installer_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(spacing.xs))
                                Text(
                                    text = stringResource(R.string.installer_empty_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(spacing.lg))
                                PrimaryPillButton(
                                    text = stringResource(R.string.installer_pick_file),
                                    onClick = onPickFile,
                                )
                            }
                        }
                        if (!uiState.canRequestPackageInstalls) {
                            StatusBanner(
                                iconRes = R.drawable.ic_info_outline,
                                iconContentDescription = stringResource(R.string.installer_permission_title),
                                title = stringResource(R.string.installer_permission_title),
                                description = stringResource(R.string.installer_permission_description),
                                onClick = onOpenUnknownSourcesSettings,
                            )
                        }
                    }

                    is InstallerPhase.Inspecting -> {
                        InstallerGroupedCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                Text(
                                    text = stringResource(R.string.installer_inspecting_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = phase.fileName
                                        ?: stringResource(R.string.installer_inspecting_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = colors.actionPrimary,
                                    trackColor = colors.border,
                                )
                            }
                        }
                    }

                    is InstallerPhase.Ready -> {
                        PackageSummaryCard(
                            metadata = phase.metadata,
                            statusIconRes = if (phase.canInstall) {
                                R.drawable.ic_check_circle
                            } else {
                                R.drawable.ic_info_outline
                            },
                            statusLabel = if (phase.canInstall) {
                                stringResource(R.string.installer_badge_compatible)
                            } else {
                                stringResource(R.string.installer_badge_permission_required)
                            },
                            emphasizeStatus = phase.canInstall,
                        )
                        if (!phase.canInstall) {
                            StatusBanner(
                                iconRes = R.drawable.ic_info_outline,
                                iconContentDescription = stringResource(R.string.installer_permission_title),
                                title = stringResource(R.string.installer_permission_title),
                                description = stringResource(R.string.installer_permission_description),
                                onClick = onOpenUnknownSourcesSettings,
                            )
                            PrimaryPillButton(
                                text = stringResource(R.string.installer_permission_action),
                                onClick = onOpenUnknownSourcesSettings,
                            )
                        } else {
                            PrimaryPillButton(
                                text = stringResource(R.string.installer_action_install),
                                onClick = onInstallClick,
                            )
                        }
                        SecondaryPillButton(
                            text = stringResource(R.string.installer_pick_another),
                            onClick = onPickFile,
                        )
                    }

                    is InstallerPhase.Invalid -> {
                        if (phase.metadata != null) {
                            PackageSummaryCard(
                                metadata = phase.metadata,
                                statusIconRes = R.drawable.ic_error_outline,
                                statusLabel = stringResource(R.string.installer_badge_invalid),
                            )
                        }
                        StatusDetailCard(
                            iconRes = R.drawable.ic_error_outline,
                            title = stringResource(R.string.installer_invalid_title),
                            message = phase.message,
                            detail = phase.detail,
                        )
                        PrimaryPillButton(
                            text = stringResource(R.string.installer_pick_another),
                            onClick = onPickFile,
                        )
                    }

                    is InstallerPhase.Unsupported -> {
                        if (phase.metadata != null) {
                            PackageSummaryCard(
                                metadata = phase.metadata,
                                statusIconRes = R.drawable.ic_info_outline,
                                statusLabel = stringResource(R.string.installer_badge_unsupported),
                            )
                        }
                        StatusDetailCard(
                            iconRes = R.drawable.ic_info_outline,
                            title = stringResource(
                                R.string.installer_unsupported_title,
                                phase.format.displayName,
                            ),
                            message = phase.message,
                            detail = stringResource(R.string.installer_unsupported_detail),
                        )
                        PrimaryPillButton(
                            text = stringResource(R.string.installer_pick_another),
                            onClick = onPickFile,
                        )
                    }

                    is InstallerPhase.Installing -> {
                        PackageSummaryCard(
                            metadata = phase.metadata,
                            statusIconRes = R.drawable.ic_info_outline,
                            statusLabel = stringResource(R.string.installer_badge_installing),
                        )
                        InstallerGroupedCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.md),
                                verticalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                Text(
                                    text = stringResource(R.string.installer_installing_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                if (phase.progress > 0f && phase.progress < 1f) {
                                    LinearProgressIndicator(
                                        progress = { phase.progress },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = colors.actionPrimary,
                                        trackColor = colors.border,
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = colors.actionPrimary,
                                        trackColor = colors.border,
                                    )
                                }
                            }
                        }
                    }

                    is InstallerPhase.PendingConfirmation -> {
                        PackageSummaryCard(
                            metadata = phase.metadata,
                            statusIconRes = R.drawable.ic_info_outline,
                            statusLabel = stringResource(R.string.installer_badge_pending),
                        )
                        StatusDetailCard(
                            iconRes = R.drawable.ic_info_outline,
                            title = stringResource(R.string.installer_pending_title),
                            message = stringResource(R.string.installer_pending_description),
                        )
                        SecondaryPillButton(
                            text = stringResource(R.string.split_notice_cancel),
                            onClick = onCancelInstall,
                        )
                    }

                    is InstallerPhase.Success -> {
                        if (phase.metadata != null) {
                            PackageSummaryCard(
                                metadata = phase.metadata,
                                statusIconRes = R.drawable.ic_check_circle,
                                statusLabel = stringResource(R.string.installer_badge_success),
                                emphasizeStatus = true,
                            )
                        }
                        StatusDetailCard(
                            iconRes = R.drawable.ic_check_circle,
                            title = stringResource(R.string.installer_success_title),
                            message = phase.message
                                ?: stringResource(R.string.installer_success_description),
                            detail = phase.packageName,
                        )
                        PrimaryPillButton(
                            text = stringResource(R.string.installer_pick_another),
                            onClick = onReset,
                        )
                        SecondaryPillButton(
                            text = stringResource(R.string.settings_back),
                            onClick = onBack,
                        )
                    }

                    is InstallerPhase.Cancelled -> {
                        if (phase.metadata != null) {
                            PackageSummaryCard(
                                metadata = phase.metadata,
                                statusIconRes = R.drawable.ic_info_outline,
                                statusLabel = stringResource(R.string.installer_badge_cancelled),
                            )
                        }
                        StatusDetailCard(
                            iconRes = R.drawable.ic_info_outline,
                            title = stringResource(R.string.installer_cancelled_title),
                            message = phase.message,
                        )
                        if (phase.metadata != null) {
                            PrimaryPillButton(
                                text = stringResource(R.string.installer_action_retry),
                                onClick = onInstallClick,
                            )
                        }
                        SecondaryPillButton(
                            text = stringResource(R.string.installer_pick_another),
                            onClick = onPickFile,
                        )
                    }

                    is InstallerPhase.Failed -> {
                        if (phase.metadata != null) {
                            PackageSummaryCard(
                                metadata = phase.metadata,
                                statusIconRes = R.drawable.ic_error_outline,
                                statusLabel = stringResource(R.string.installer_badge_failed),
                            )
                        }
                        StatusDetailCard(
                            iconRes = R.drawable.ic_error_outline,
                            title = stringResource(R.string.installer_failed_title),
                            message = phase.message,
                            detail = phase.detail ?: phase.statusCode?.let { "Código de estado: $it" },
                        )
                        if (phase.metadata != null) {
                            PrimaryPillButton(
                                text = stringResource(R.string.installer_action_retry),
                                onClick = onInstallClick,
                            )
                        }
                        SecondaryPillButton(
                            text = stringResource(R.string.installer_pick_another),
                            onClick = onPickFile,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusDetailCard(
    iconRes: Int,
    title: String,
    message: String,
    detail: String? = null,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    InstallerGroupedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(spacing.statusIconSize),
            )
            Spacer(modifier = Modifier.width(spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(spacing.xxs))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                if (!detail.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(spacing.xs))
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    Button(
        onClick = onClick,
        shape = shapes.pill,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.actionPrimary,
            contentColor = colors.onActionPrimary,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun SecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    OutlinedButton(
        onClick = onClick,
        shape = shapes.pill,
        border = BorderStroke(spacing.borderWidth, colors.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
