package com.example.alambique.ui

import android.app.Application
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alambique.data.local.SafUriFormatter
import com.example.alambique.data.local.ThemePreferences
import com.example.alambique.data.repository.AndroidAppRepository
import com.example.alambique.domain.model.AppFilter
import com.example.alambique.domain.model.ExtractionResult
import com.example.alambique.domain.model.InstalledApp
import com.example.alambique.domain.model.ThemeMode
import com.example.alambique.domain.repository.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class MainViewModel(
    private val repository: AppRepository,
    private val themePreferences: ThemePreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val allAppsFlow = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val filterFlow = MutableStateFlow(AppFilter.USER)
    private val searchQueryFlow = MutableStateFlow("")

    private var pendingAppToExtract: InstalledApp? = null

    // Caché acotada en memoria para evitar decodificar iconos repetidamente al hacer scroll
    private val iconCache = LruCache<String, ImageBitmap>(MAX_CACHED_ICONS)

    init {
        observeThemeMode()
        observeFilteredApps()
        loadApps()
    }

    private fun observeThemeMode() {
        viewModelScope.launch {
            themePreferences.themeMode.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
    }

    private fun observeFilteredApps() {
        viewModelScope.launch {
            combine(
                allAppsFlow,
                filterFlow,
                searchQueryFlow.debounce(SEARCH_DEBOUNCE_MS).distinctUntilChanged(),
            ) { apps, filter, query ->
                val trimmedQuery = query.trim()
                val filtered = filterApps(apps, filter, trimmedQuery)
                trimmedQuery to filtered
            }
                .flowOn(Dispatchers.Default)
                .collect { (appliedQuery, filtered) ->
                    _uiState.update { state ->
                        state.copy(
                            displayedApps = filtered,
                            appliedQuery = appliedQuery,
                        )
                    }
                }
        }
    }

    fun loadApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            try {
                val savedUri = repository.getSavedOutputTreeUri()
                val apps = repository.getInstalledApps()
                allAppsFlow.value = apps
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        hasOutputFolder = savedUri != null,
                        outputFolderPath = SafUriFormatter.formatReadablePath(savedUri),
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
        if (filterFlow.value == filter) return
        filterFlow.value = filter
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun onSearchOpen() {
        _uiState.update { it.copy(isSearchOpen = true) }
    }

    fun onSearchQueryChanged(query: String) {
        searchQueryFlow.value = query
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onSearchClose() {
        searchQueryFlow.value = ""
        _uiState.update {
            it.copy(
                isSearchOpen = false,
                searchQuery = "",
                appliedQuery = "",
            )
        }
    }

    fun onOpenSettings() {
        _uiState.update { it.copy(isSettingsOpen = true) }
    }

    fun onCloseSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
        }
    }

    fun onChangeFolderRequested() {
        pendingAppToExtract = null
        _uiState.update { it.copy(requestFolderPicker = true) }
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
            if (app.isSplitApk && !repository.hasSeenSplitNotice()) {
                _uiState.update { it.copy(splitNoticeApp = app) }
                return@launch
            }
            proceedWithExtraction(app)
        }
    }

    fun onSplitNoticeConfirmed() {
        val app = _uiState.value.splitNoticeApp ?: return
        _uiState.update { it.copy(splitNoticeApp = null) }
        viewModelScope.launch {
            repository.markSplitNoticeSeen()
            proceedWithExtraction(app)
        }
    }

    fun onSplitNoticeDismissed() {
        _uiState.update { it.copy(splitNoticeApp = null) }
    }

    private suspend fun proceedWithExtraction(app: InstalledApp) {
        val savedTreeUri = repository.getSavedOutputTreeUri()
        if (savedTreeUri == null) {
            pendingAppToExtract = app
            _uiState.update {
                it.copy(
                    hasOutputFolder = false,
                    outputFolderPath = null,
                    requestFolderPicker = true,
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    hasOutputFolder = true,
                    outputFolderPath = SafUriFormatter.formatReadablePath(savedTreeUri),
                )
            }
            startExtraction(app, savedTreeUri)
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
                        text = "Se canceló la selección de carpeta.",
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
                        outputFolderPath = null,
                        feedback = FeedbackMessage(
                            text = "No se pudo guardar el permiso de acceso a la carpeta seleccionada.",
                            kind = FeedbackKind.ERROR,
                        ),
                    )
                }
                return@launch
            }

            val readablePath = SafUriFormatter.formatReadablePath(uri)
            _uiState.update {
                it.copy(
                    hasOutputFolder = true,
                    outputFolderPath = readablePath,
                    feedback = if (app == null) {
                        FeedbackMessage(
                            text = "Carpeta destino actualizada.",
                            kind = FeedbackKind.SUCCESS,
                        )
                    } else {
                        it.feedback
                    },
                )
            }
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
                        text = if (result.isSplitBundle) {
                            "Paquete completo guardado (.apks, ${result.apkCount} archivos): ${result.fileName}"
                        } else {
                            "APK guardado: ${result.fileName}"
                        },
                        kind = FeedbackKind.SUCCESS,
                    ),
                )

                is ExtractionResult.Error -> state.copy(
                    extractingPackageName = null,
                    hasOutputFolder = if (result.needsFolderRepick) false else state.hasOutputFolder,
                    outputFolderPath = if (result.needsFolderRepick) null else state.outputFolderPath,
                    feedback = FeedbackMessage(
                        text = result.message,
                        kind = FeedbackKind.ERROR,
                    ),
                )
            }
        }
    }

    private fun filterApps(
        apps: List<InstalledApp>,
        filter: AppFilter,
        query: String,
    ): List<InstalledApp> {
        val byType = when (filter) {
            AppFilter.USER -> apps.filter { !it.isSystemApp }
            AppFilter.SYSTEM -> apps.filter { it.isSystemApp }
        }
        if (query.isEmpty()) return byType
        val normalized = query.lowercase()
        return byType.filter { app ->
            app.name.lowercase().contains(normalized) ||
                app.packageName.lowercase().contains(normalized)
        }
    }

    companion object {
        private const val MAX_CACHED_ICONS = 120
        private const val SEARCH_DEBOUNCE_MS = 150L

        fun factory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(
                        repository = AndroidAppRepository(application),
                        themePreferences = ThemePreferences(application),
                    ) as T
                }
            }
        }
    }
}
