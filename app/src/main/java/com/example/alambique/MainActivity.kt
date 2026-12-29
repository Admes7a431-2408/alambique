package com.example.alambique

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alambique.ui.MainViewModel
import com.example.alambique.ui.screen.MainScreen
import com.example.alambique.ui.theme.AlambiqueTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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

            AlambiqueTheme {
                MainScreen(
                    uiState = uiState,
                    onFilterSelected = viewModel::onFilterSelected,
                    onAppClicked = viewModel::onAppClicked,
                    onFeedbackConsumed = viewModel::onFeedbackConsumed,
                    loadIcon = viewModel::getAppIcon,
                )
            }
        }
    }
}
