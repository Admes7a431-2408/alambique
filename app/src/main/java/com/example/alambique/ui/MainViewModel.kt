package com.example.alambique.ui

import android.app.Application
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alambique.data.repository.AndroidAppRepository
import com.example.alambique.domain.model.AppFilter
import com.example.alambique.domain.model.ExtractionResult
import com.example.alambique.domain.model.InstalledApp
import com.example.alambique.domain.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: AppRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var allApps: List<InstalledApp> = emptyList()
    private var pendingAppToExtract: InstalledApp? = null

    // Caché acotada en memoria para evitar cargar todos los iconos a la vez
    private val iconCache = LruCache<String, ImageBitmap>(MAX_CACHED_ICONS)

    init {
        loadApps()
    }

    fun loadApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            try {
                val hasFolder = repository.getSavedOutputTreeUri() != null
                allApps = repository.getInstalledApps()
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        hasOutputFolder = hasFolder,
                        displayedApps = filterApps(allApps, state.selectedFilter),
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = "No se pudieron listar las aplicaciones: ${e.localizedMessage ?: "error desconocido"}.",
                    )
                }
            }
        }
    }

    fun onFilterSelected(filter: AppFilter) {
        _uiState.update { state ->
            if (state.selectedFilter == filter) {
                state
            } else {
                state.copy(
                    selectedFilter = filter,
                    displayedApps = filterApps(allApps, filter),
                )
            }
        }
    }

    suspend fun getAppIcon(packageName: String): ImageBitmap? {
        iconCache.get(packageName)?.let { return it }
        val loaded = repository.loadAppIcon(packageName) ?: return null
        iconCache.put(packageName, loaded)
        return loaded
    }

    fun onAppClicked(app: InstalledApp) {
        if (_uiState.value.extractingPackageName != null) return

        viewModelScope.launch {
            val savedTreeUri = repository.getSavedOutputTreeUri()
            if (savedTreeUri == null) {
                pendingAppToExtract = app
                _uiState.update {
                    it.copy(
                        hasOutputFolder = false,
                        requestFolderPicker = true,
                    )
                }
            } else {
                _uiState.update { it.copy(hasOutputFolder = true) }
                startExtraction(app, savedTreeUri)
            }
        }
    }

    fun onFolderPickerLaunched() {
        _uiState.update { it.copy(requestFolderPicker = false) }
    }

    fun onFolderSelected(uri: Uri?) {
        val app = pendingAppToExtract
        pendingAppToExtract = null

        if (uri == null) {
            _uiState.update {
                it.copy(
                    feedback = FeedbackMessage(
                        text = "Se canceló la selección de carpeta. No se extrajo ningún APK.",
                        kind = FeedbackKind.INFO,
                    ),
                )
            }
            return
        }

        viewModelScope.launch {
            val saveResult = repository.saveOutputTreeUri(uri)
            if (saveResult.isFailure) {
                _uiState.update {
                    it.copy(
                        hasOutputFolder = false,
                        feedback = FeedbackMessage(
                            text = "No se pudo guardar el permiso de acceso a la carpeta seleccionada.",
                            kind = FeedbackKind.ERROR,
                        ),
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(hasOutputFolder = true) }
            if (app != null) {
                startExtraction(app, uri)
            }
        }
    }

    fun onFeedbackConsumed() {
        _uiState.update { it.copy(feedback = null) }
    }

    private suspend fun startExtraction(app: InstalledApp, treeUri: Uri) {
        _uiState.update { it.copy(extractingPackageName = app.packageName) }

        val result = repository.extractApk(app, treeUri)
        _uiState.update { state ->
            when (result) {
                is ExtractionResult.Success -> state.copy(
                    extractingPackageName = null,
                    hasOutputFolder = true,
                    feedback = FeedbackMessage(
                        text = "APK guardado: ${result.fileName}",
                        kind = FeedbackKind.SUCCESS,
                    ),
                )

                is ExtractionResult.Error -> state.copy(
                    extractingPackageName = null,
                    hasOutputFolder = if (result.needsFolderRepick) false else state.hasOutputFolder,
                    feedback = FeedbackMessage(
                        text = result.message,
                        kind = FeedbackKind.ERROR,
                    ),
                )
            }
        }
    }

    private fun filterApps(apps: List<InstalledApp>, filter: AppFilter): List<InstalledApp> {
        return when (filter) {
            AppFilter.USER -> apps.filter { !it.isSystemApp }
            AppFilter.SYSTEM -> apps.filter { it.isSystemApp }
        }
    }

    companion object {
        private const val MAX_CACHED_ICONS = 80

        fun factory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(AndroidAppRepository(application)) as T
                }
            }
        }
    }
}
