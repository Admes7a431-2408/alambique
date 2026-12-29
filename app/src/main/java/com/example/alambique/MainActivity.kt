package com.example.alambique

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alambique.domain.model.ThemeMode
import com.example.alambique.ui.MainViewModel
import com.example.alambique.ui.screen.MainScreen
import com.example.alambique.ui.screen.SettingsScreen
import com.example.alambique.ui.theme.AlambiqueTheme
import com.example.alambique.ui.theme.rememberReduceMotion

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (uiState.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val reduceMotion = rememberReduceMotion()
            val transitionDuration = if (reduceMotion) 0 else 220

            val folderPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree(),
            ) { uri ->
                viewModel.onFolderSelected(uri)
            }

            LaunchedEffect(uiState.requestFolderPicker) {
                if (uiState.requestFolderPicker) {
                    viewModel.onFolderPickerLaunched()
                    folderPickerLauncher.launch(null)
                }
            }

            BackHandler(enabled = uiState.isSettingsOpen) {
                viewModel.onCloseSettings()
            }

            BackHandler(enabled = !uiState.isSettingsOpen && uiState.isSearchOpen) {
                viewModel.onSearchClose()
            }

            AlambiqueTheme(darkTheme = useDarkTheme) {
                AnimatedContent(
                    targetState = uiState.isSettingsOpen,
                    transitionSpec = {
                        if (targetState) {
                            (slideInHorizontally(tween(transitionDuration)) { it / 10 } + fadeIn(tween(transitionDuration)))
                                .togetherWith(
                                    slideOutHorizontally(tween(transitionDuration)) { -it / 10 } + fadeOut(tween(transitionDuration)),
                                )
                        } else {
                            (slideInHorizontally(tween(transitionDuration)) { -it / 10 } + fadeIn(tween(transitionDuration)))
                                .togetherWith(
                                    slideOutHorizontally(tween(transitionDuration)) { it / 10 } + fadeOut(tween(transitionDuration)),
                                )
                        }
                    },
                    label = "screen_transition",
                ) { settingsOpen ->
                    if (settingsOpen) {
                        SettingsScreen(
                            uiState = uiState,
                            onBack = viewModel::onCloseSettings,
                            onChangeFolder = viewModel::onChangeFolderRequested,
                            onThemeSelected = viewModel::onThemeModeSelected,
                            onOpenRepository = ::openRepositoryInBrowser,
                            onFeedbackConsumed = viewModel::onFeedbackConsumed,
                        )
                    } else {
                        MainScreen(
                            uiState = uiState,
                            onFilterSelected = viewModel::onFilterSelected,
                            onAppClicked = viewModel::onAppClicked,
                            onChangeFolder = viewModel::onChangeFolderRequested,
                            onOpenSettings = viewModel::onOpenSettings,
                            onSearchOpen = viewModel::onSearchOpen,
                            onSearchQueryChange = viewModel::onSearchQueryChanged,
                            onSearchClose = viewModel::onSearchClose,
                            onFeedbackConsumed = viewModel::onFeedbackConsumed,
                            onSplitNoticeConfirmed = viewModel::onSplitNoticeConfirmed,
                            onSplitNoticeDismissed = viewModel::onSplitNoticeDismissed,
                            loadIcon = viewModel::getAppIcon,
                        )
                    }
                }
            }
        }
    }

    private fun openRepositoryInBrowser() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL))
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Sin navegador disponible; no se agrega permiso INTERNET
        }
    }

    private companion object {
        const val REPO_URL = "https://github.com/Admes7a431-2408/alambique"
    }
}
