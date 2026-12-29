package com.example.alambique.domain.installer

import android.net.Uri
import kotlinx.coroutines.flow.Flow

interface InstallerRepository {
    val installEvents: Flow<InstallResult>

    fun canRequestPackageInstalls(): Boolean

    suspend fun inspectPackage(uri: Uri): Result<PackageMetadata>

    suspend fun startInstall(request: InstallRequest): InstallResult

    suspend fun abandonSession(sessionId: Int)

    fun clearStagedCache()
}
