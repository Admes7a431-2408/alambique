package com.example.alambique.ui

import com.example.alambique.domain.model.AppFilter
import com.example.alambique.domain.model.InstalledApp
import com.example.alambique.domain.model.ThemeMode

enum class FeedbackKind {
    SUCCESS,
    ERROR,
    INFO,
}

data class FeedbackMessage(
    val text: String,
    val kind: FeedbackKind,
)

data class MainUiState(
    val isLoading: Boolean = true,
    val selectedFilter: AppFilter = AppFilter.USER,
    val displayedApps: List<InstalledApp> = emptyList(),
    val extractingPackageName: String? = null,
    val hasOutputFolder: Boolean = false,
    val outputFolderPath: String? = null,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    val appliedQuery: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isSettingsOpen: Boolean = false,
    val loadError: String? = null,
    val feedback: FeedbackMessage? = null,
    val requestFolderPicker: Boolean = false,
    val splitNoticeApp: InstalledApp? = null,
)
