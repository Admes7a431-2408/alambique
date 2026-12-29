package com.example.alambique.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import com.example.alambique.R
import com.example.alambique.domain.model.AppFilter
import com.example.alambique.domain.model.InstalledApp
import com.example.alambique.ui.FeedbackKind
import com.example.alambique.ui.MainUiState
import com.example.alambique.ui.components.AlambiqueSnackbar
import com.example.alambique.ui.components.AppListItem
import com.example.alambique.ui.components.AppListSkeleton
import com.example.alambique.ui.components.EmptyOrErrorState
import com.example.alambique.ui.components.SegmentedFilterControl
import com.example.alambique.ui.components.StatusBanner
import com.example.alambique.ui.theme.AlambiqueThemeTokens
import com.example.alambique.ui.theme.rememberReduceMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: MainUiState,
    onFilterSelected: (AppFilter) -> Unit,
    onAppClicked: (InstalledApp) -> Unit,
    onFeedbackConsumed: () -> Unit,
    loadIcon: suspend (String) -> ImageBitmap?,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val reduceMotion = rememberReduceMotion()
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
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    scrolledContainerColor = colors.surface,
                    titleContentColor = colors.textPrimary,
                ),
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                AlambiqueSnackbar(
                    data = data,
                    kind = activeFeedbackKind,
                )
            }
        },
        containerColor = colors.canvas,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            HorizontalDivider(
                thickness = spacing.borderWidth,
                color = colors.border,
            )

            SegmentedFilterControl(
                selectedFilter = uiState.selectedFilter,
                onFilterSelected = onFilterSelected,
                modifier = Modifier.padding(
                    horizontal = spacing.md,
                    vertical = spacing.sm,
                ),
            )

            val animDuration = if (reduceMotion) 0 else 180
            AnimatedVisibility(
                visible = !uiState.isLoading && uiState.loadError == null && !uiState.hasOutputFolder,
                enter = fadeIn(animationSpec = tween(durationMillis = animDuration)),
                exit = fadeOut(animationSpec = tween(durationMillis = animDuration)),
            ) {
                StatusBanner(
                    iconRes = R.drawable.ic_folder_outline,
                    iconContentDescription = stringResource(R.string.no_folder_title),
                    title = stringResource(R.string.no_folder_title),
                    description = stringResource(R.string.no_folder_description),
                    modifier = Modifier.padding(
                        start = spacing.md,
                        end = spacing.md,
                        bottom = spacing.sm,
                    ),
                )
            }

            HorizontalDivider(
                thickness = spacing.borderWidth,
                color = colors.border,
            )

            when {
                uiState.isLoading -> {
                    AppListSkeleton()
                }

                uiState.loadError != null -> {
                    EmptyOrErrorState(
                        iconRes = R.drawable.ic_error_outline,
                        iconContentDescription = stringResource(R.string.error_title),
                        title = stringResource(R.string.error_title),
                        message = uiState.loadError,
                    )
                }

                uiState.displayedApps.isEmpty() -> {
                    EmptyOrErrorState(
                        iconRes = R.drawable.ic_apps_outline,
                        iconContentDescription = stringResource(R.string.empty_title),
                        title = stringResource(R.string.empty_title),
                        message = stringResource(R.string.empty_list),
                    )
                }

                else -> {
                    val isBusy = uiState.extractingPackageName != null
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(
                            items = uiState.displayedApps,
                            key = { _, app -> app.packageName },
                        ) { index, app ->
                            AppListItem(
                                app = app,
                                isExtracting = uiState.extractingPackageName == app.packageName,
                                enabled = !isBusy,
                                loadIcon = loadIcon,
                                onClick = { onAppClicked(app) },
                            )
                            if (index < uiState.displayedApps.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(
                                        start = spacing.md + spacing.iconSize + spacing.sm,
                                    ),
                                    thickness = spacing.borderWidth,
                                    color = colors.border,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
