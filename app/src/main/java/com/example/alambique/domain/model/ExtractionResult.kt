package com.example.alambique.domain.model

sealed interface ExtractionResult {
    data class Success(
        val appName: String,
        val fileName: String,
        val isSplitBundle: Boolean,
        val apkCount: Int,
    ) : ExtractionResult

    data class Error(
        val message: String,
        val needsFolderRepick: Boolean = false,
    ) : ExtractionResult
}
