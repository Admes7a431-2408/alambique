package com.example.alambique.domain.repository

import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import com.example.alambique.domain.model.ExtractionResult
import com.example.alambique.domain.model.InstalledApp

interface AppRepository {
    suspend fun getInstalledApps(): List<InstalledApp>
    suspend fun loadAppIcon(packageName: String): ImageBitmap?
    suspend fun getSavedOutputTreeUri(): Uri?
    suspend fun saveOutputTreeUri(uri: Uri): Result<Unit>
    suspend fun clearSavedOutputTreeUri()
    suspend fun hasSeenSplitNotice(): Boolean
    suspend fun markSplitNoticeSeen()
    suspend fun extractApk(app: InstalledApp, treeUri: Uri): ExtractionResult
}
