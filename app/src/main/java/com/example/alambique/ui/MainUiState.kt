package com.example.alambique.ui

import com.example.alambique.domain.model.AppFilter
import com.example.alambique.domain.model.InstalledApp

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
    val loadError: String? = null,
    val feedback: FeedbackMessage? = null,
    val requestFolderPicker: Boolean = false,
)
