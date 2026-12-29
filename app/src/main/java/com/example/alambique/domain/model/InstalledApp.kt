package com.example.alambique.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class InstalledApp(
    val name: String,
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val sourceDir: String,
    val isSystemApp: Boolean,
)
