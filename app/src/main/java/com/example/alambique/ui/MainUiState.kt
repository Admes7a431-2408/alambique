package com.example.alambique.ui

import com.example.alambique.domain.model.AppFilter
import com.example.alambique.domain.model.InstalledApp

data class MainUiState(
    val isLoading: Boolean = true,
    val selectedFilter: AppFilter = AppFilter.USER,
    val displayedApps: List<InstalledApp> = emptyList(),
    val extractingPackageName: String? = null,
    val loadError: String? = null,
    val feedbackMessage: String? = null,
    val requestFolderPicker: Boolean = false,
)
