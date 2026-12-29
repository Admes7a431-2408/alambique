package com.example.alambique.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.example.alambique.BuildConfig
import com.example.alambique.R
import com.example.alambique.domain.model.ThemeMode
import com.example.alambique.ui.FeedbackKind
import com.example.alambique.ui.MainUiState
import com.example.alambique.ui.components.AlambiqueSnackbar
import com.example.alambique.ui.theme.AlambiqueThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onChangeFolder: () -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onOpenRepository: () -> Unit,
    onFeedbackConsumed: () -> Unit,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    val snackbarHostState = remember { SnackbarHostState() }
    var activeFeedbackKind by remember { mutableStateOf(FeedbackKind.INFO) }

    LaunchedEffect(uiState.feedback) {
        val feedback = uiState.feedback ?: return@LaunchedEffect
        activeFeedbackKind = feedback.kind
        snackbarHostState.showSnackbar(feedback.text)
        onFeedbackConsumed()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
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
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                AlambiqueSnackbar(data = data, kind = activeFeedbackKind)
            }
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

            Column(modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.md)) {
                // Sección: Carpeta de destino
                SectionHeader(text = stringResource(R.string.settings_section_folder))
                Spacer(modifier = Modifier.height(spacing.xs))
                GroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = spacing.minTouchTarget)
                            .clickable(role = Role.Button, onClick = onChangeFolder)
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_folder_outline),
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(spacing.statusIconSize),
                        )
                        Spacer(modifier = Modifier.width(spacing.sm))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.outputFolderPath
                                    ?: stringResource(R.string.settings_folder_none),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = stringResource(R.string.settings_folder_change),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(spacing.statusIconSize),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                // Sección: Tema
                SectionHeader(text = stringResource(R.string.settings_section_theme))
                Spacer(modifier = Modifier.height(spacing.xs))
                GroupedCard {
                    val options = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.theme_light),
                        ThemeMode.DARK to stringResource(R.string.theme_dark),
                    )
                    options.forEachIndexed { index, (mode, label) ->
                        val isSelected = uiState.themeMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = spacing.minTouchTarget)
                                .background(
                                    if (isSelected) colors.surfaceSubtle else colors.surface,
                                )
                                .clickable(role = Role.RadioButton) { onThemeSelected(mode) }
                                .padding(horizontal = spacing.md, vertical = spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (isSelected) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = label,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(spacing.statusIconSize),
                                )
                            }
                        }
                        if (index < options.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = spacing.md),
                                thickness = spacing.borderWidth,
                                color = colors.border,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                // Sección: Información de la app
                SectionHeader(text = stringResource(R.string.settings_section_about))
                Spacer(modifier = Modifier.height(spacing.xs))
                GroupedCard {
                    InfoRow(
                        label = stringResource(R.string.app_name),
                        value = stringResource(R.string.about_privacy_line),
                    )
                    CardDivider()
                    InfoRow(
                        label = stringResource(R.string.about_version_label),
                        value = BuildConfig.VERSION_NAME,
                    )
                    CardDivider()
                    InfoRow(
                        label = stringResource(R.string.about_developer_label),
                        value = stringResource(R.string.about_developer_value),
                    )
                    CardDivider()
                    InfoRow(
                        label = stringResource(R.string.about_license_label),
                        value = stringResource(R.string.about_license_value),
                    )
                    CardDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = spacing.minTouchTarget)
                            .clickable(role = Role.Button, onClick = onOpenRepository)
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.about_repo_label),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = stringResource(R.string.about_repo_value),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.ic_open_in_new),
                            contentDescription = stringResource(R.string.about_repo_label),
                            tint = colors.textMuted,
                            modifier = Modifier.size(spacing.statusIconSize),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = AlambiqueThemeTokens.colors.textSecondary,
        modifier = Modifier.padding(horizontal = AlambiqueThemeTokens.spacing.xxs),
    )
}

@Composable
private fun GroupedCard(content: @Composable () -> Unit) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    Column(
        modifier = Modifier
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
private fun CardDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = AlambiqueThemeTokens.spacing.md),
        thickness = AlambiqueThemeTokens.spacing.borderWidth,
        color = AlambiqueThemeTokens.colors.border,
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.md, vertical = spacing.sm),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
    }
}
