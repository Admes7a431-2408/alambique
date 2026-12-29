package com.example.alambique.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.alambique.R
import com.example.alambique.domain.model.AppFilter
import com.example.alambique.domain.model.InstalledApp
import com.example.alambique.ui.FeedbackKind
import com.example.alambique.ui.MainUiState
import com.example.alambique.ui.components.AlambiqueSnackbar
import com.example.alambique.ui.components.AppListItem
import com.example.alambique.ui.components.AppListSkeleton
import com.example.alambique.ui.components.EmptyOrErrorState
import com.example.alambique.ui.components.FloatingSearchBar
import com.example.alambique.ui.components.SegmentedControl
import com.example.alambique.ui.components.StatusBanner
import com.example.alambique.ui.theme.AlambiqueThemeTokens
import com.example.alambique.ui.theme.rememberReduceMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: MainUiState,
    onFilterSelected: (AppFilter) -> Unit,
    onAppClicked: (InstalledApp) -> Unit,
    onChangeFolder: () -> Unit,
    onOpenInstaller: () -> Unit,
    onOpenSettings: () -> Unit,
    onSearchOpen: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    onFeedbackConsumed: () -> Unit,
    onSplitNoticeConfirmed: () -> Unit,
    onSplitNoticeDismissed: () -> Unit,
    loadIcon: suspend (String) -> ImageBitmap?,
) {
    val colors = AlambiqueThemeTokens.colors
    val spacing = AlambiqueThemeTokens.spacing
    val shapes = AlambiqueThemeTokens.shapes
    val reduceMotion = rememberReduceMotion()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeFeedbackKind by remember { mutableStateOf(FeedbackKind.INFO) }

    // Volver al inicio al alternar Usuario / Sistema
    LaunchedEffect(uiState.selectedFilter) {
        listState.scrollToItem(0)
    }

    LaunchedEffect(uiState.feedback) {
        val feedback = uiState.feedback ?: return@LaunchedEffect
        activeFeedbackKind = feedback.kind
        snackbarHostState.showSnackbar(
            message = feedback.text,
            duration = SnackbarDuration.Long,
        )
        onFeedbackConsumed()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                    },
                    actions = {
                        IconButton(onClick = onOpenInstaller) {
                            Icon(
                                painter = painterResource(R.drawable.ic_install_outline),
                                contentDescription = stringResource(R.string.menu_installer),
                                tint = colors.textPrimary,
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings_outline),
                                contentDescription = stringResource(R.string.menu_settings),
                                tint = colors.textPrimary,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.surface,
                        scrolledContainerColor = colors.surface,
                        titleContentColor = colors.textPrimary,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            },
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 72.dp),
                ) { data ->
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

                SegmentedControl(
                    options = listOf(
                        AppFilter.USER to stringResource(R.string.filter_user),
                        AppFilter.SYSTEM to stringResource(R.string.filter_system),
                    ),
                    selectedOption = uiState.selectedFilter,
                    onOptionSelected = onFilterSelected,
                    groupContentDescription = stringResource(R.string.filter_section_description),
                    modifier = Modifier.padding(
                        horizontal = spacing.md,
                        vertical = spacing.sm,
                    ),
                )

                if (uiState.isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.md),
                        color = colors.actionPrimary,
                        trackColor = colors.border,
                    )
                }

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
                        onClick = onChangeFolder,
                        modifier = Modifier.padding(
                            start = spacing.md,
                            end = spacing.md,
                            bottom = spacing.sm,
                        ),
                    )
                }

                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.md, vertical = spacing.xs)
                                .clip(shapes.cardLarge)
                                .background(colors.surface)
                                .border(
                                    border = BorderStroke(spacing.borderWidth, colors.border),
                                    shape = shapes.cardLarge,
                                ),
                        ) {
                            AppListSkeleton()
                        }
                    }

                    uiState.loadError != null -> {
                        EmptyOrErrorState(
                            iconRes = R.drawable.ic_error_outline,
                            iconContentDescription = stringResource(R.string.error_title),
                            title = stringResource(R.string.error_title),
                            message = uiState.loadError,
                        )
                    }

                    uiState.displayedApps.isEmpty() && uiState.appliedQuery.isNotEmpty() -> {
                        EmptyOrErrorState(
                            iconRes = R.drawable.ic_search,
                            iconContentDescription = stringResource(R.string.no_results_title),
                            title = stringResource(R.string.no_results_title),
                            message = stringResource(
                                R.string.no_results_description,
                                uiState.appliedQuery,
                            ),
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
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = spacing.md)
                                .padding(bottom = spacing.xs)
                                .clip(shapes.cardLarge)
                                .background(colors.surface)
                                .border(
                                    border = BorderStroke(spacing.borderWidth, colors.border),
                                    shape = shapes.cardLarge,
                                ),
                        ) {
                            Crossfade(
                                targetState = uiState.selectedFilter,
                                animationSpec = tween(durationMillis = if (reduceMotion) 0 else 150),
                                label = "filter_list_crossfade",
                            ) { _ ->
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 84.dp),
                                ) {
                                    itemsIndexed(
                                        items = uiState.displayedApps,
                                        key = { _, app -> app.packageName },
                                        contentType = { _, _ -> "app_row" },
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
        }

        if (!uiState.isLoading && uiState.loadError == null) {
            FloatingSearchBar(
                isOpen = uiState.isSearchOpen,
                query = uiState.searchQuery,
                onOpen = onSearchOpen,
                onQueryChange = onSearchQueryChange,
                onClose = onSearchClose,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        val splitApp = uiState.splitNoticeApp
        if (splitApp != null) {
            AlertDialog(
                onDismissRequest = onSplitNoticeDismissed,
                containerColor = colors.surface,
                shape = shapes.cardLarge,
                title = {
                    Text(
                        text = stringResource(R.string.split_notice_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                },
                text = {
                    Text(
                        text = stringResource(
                            R.string.split_notice_message,
                            splitApp.name,
                            splitApp.apkCount,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                },
                dismissButton = {
                    TextButton(onClick = onSplitNoticeDismissed) {
                        Text(
                            text = stringResource(R.string.split_notice_cancel),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onSplitNoticeConfirmed) {
                        Text(
                            text = stringResource(R.string.split_notice_confirm),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                        )
                    }
                },
            )
        }
    }
}
