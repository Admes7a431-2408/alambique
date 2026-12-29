package com.example.alambique

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alambique.domain.model.ThemeMode
import com.example.alambique.ui.MainViewModel
import com.example.alambique.ui.installer.InstallerScreen
import com.example.alambique.ui.installer.InstallerViewModel
import com.example.alambique.ui.screen.MainScreen
import com.example.alambique.ui.screen.SettingsScreen
import com.example.alambique.ui.theme.AlambiqueTheme
import com.example.alambique.ui.theme.rememberReduceMotion

private enum class AppDestination {
    MAIN,
    SETTINGS,
    INSTALLER,
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory(application)
    }

    private val installerViewModel: InstallerViewModel by viewModels {
        InstallerViewModel.factory(application)
    }

    override fun onResume() {
        super.onResume()
        installerViewModel.refreshPermissionStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val installerState by installerViewModel.uiState.collectAsStateWithLifecycle()
            var isInstallerOpen by remember { mutableStateOf(false) }

            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (uiState.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val reduceMotion = rememberReduceMotion()
            val transitionDuration = if (reduceMotion) 0 else 220

            val destination = when {
                isInstallerOpen -> AppDestination.INSTALLER
                uiState.isSettingsOpen -> AppDestination.SETTINGS
                else -> AppDestination.MAIN
            }

            val folderPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree(),
            ) { uri ->
                viewModel.onFolderSelected(uri)
            }

            val packagePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                installerViewModel.onPackageSelected(uri)
            }

            val unknownSourcesLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
            ) {
                installerViewModel.refreshPermissionStatus()
            }

            LaunchedEffect(uiState.requestFolderPicker) {
                if (uiState.requestFolderPicker) {
                    viewModel.onFolderPickerLaunched()
                    folderPickerLauncher.launch(null)
                }
            }

            LaunchedEffect(installerState.pendingConfirmIntent) {
                val confirmIntent = installerState.pendingConfirmIntent ?: return@LaunchedEffect
                installerViewModel.onConfirmIntentLaunched()
                try {
                    startActivity(confirmIntent)
                } catch (_: ActivityNotFoundException) {
                    installerViewModel.onConfirmIntentLaunchFailed(
                        getString(R.string.installer_confirm_launch_error),
                    )
                } catch (_: SecurityException) {
                    installerViewModel.onConfirmIntentLaunchFailed(
                        getString(R.string.installer_confirm_launch_error),
                    )
                }
            }

            BackHandler(enabled = destination == AppDestination.INSTALLER) {
                isInstallerOpen = false
            }

            BackHandler(enabled = destination == AppDestination.SETTINGS) {
                viewModel.onCloseSettings()
            }

            BackHandler(enabled = destination == AppDestination.MAIN && uiState.isSearchOpen) {
                viewModel.onSearchClose()
            }

            AlambiqueTheme(darkTheme = useDarkTheme) {
                AnimatedContent(
                    targetState = destination,
                    transitionSpec = {
                        val goingForward = targetState != AppDestination.MAIN
                        if (goingForward) {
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
                ) { current ->
                    when (current) {
                        AppDestination.SETTINGS -> {
                            SettingsScreen(
                                uiState = uiState,
                                onBack = viewModel::onCloseSettings,
                                onChangeFolder = viewModel::onChangeFolderRequested,
                                onThemeSelected = viewModel::onThemeModeSelected,
                                onOpenRepository = ::openRepositoryInBrowser,
                                onFeedbackConsumed = viewModel::onFeedbackConsumed,
                            )
                        }

                        AppDestination.INSTALLER -> {
                            InstallerScreen(
                                uiState = installerState,
                                onBack = { isInstallerOpen = false },
                                onPickFile = {
                                    packagePickerLauncher.launch(arrayOf("*/*"))
                                },
                                onOpenUnknownSourcesSettings = {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        Uri.parse("package:$packageName"),
                                    )
                                    try {
                                        unknownSourcesLauncher.launch(intent)
                                    } catch (_: ActivityNotFoundException) {
                                        installerViewModel.refreshPermissionStatus()
                                    }
                                },
                                onInstallClick = installerViewModel::onInstallClicked,
                                onCancelInstall = installerViewModel::onCancelInstall,
                                onReset = installerViewModel::onReset,
                            )
                        }

                        AppDestination.MAIN -> {
                            MainScreen(
                                uiState = uiState,
                                onFilterSelected = viewModel::onFilterSelected,
                                onAppClicked = viewModel::onAppClicked,
                                onChangeFolder = viewModel::onChangeFolderRequested,
                                onOpenInstaller = {
                                    installerViewModel.refreshPermissionStatus()
                                    isInstallerOpen = true
                                },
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
