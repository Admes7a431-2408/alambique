package com.example.alambique.ui.installer

import android.content.Intent
import androidx.compose.runtime.Immutable
import com.example.alambique.domain.installer.PackageFormat
import com.example.alambique.domain.installer.PackageMetadata

@Immutable
sealed interface InstallerPhase {
    data object Idle : InstallerPhase

    data class Inspecting(val fileName: String? = null) : InstallerPhase

    data class Ready(
        val metadata: PackageMetadata,
        val canInstall: Boolean,
    ) : InstallerPhase

    data class Invalid(
        val metadata: PackageMetadata?,
        val message: String,
        val detail: String? = null,
    ) : InstallerPhase

    data class Unsupported(
        val metadata: PackageMetadata?,
        val format: PackageFormat,
        val message: String,
    ) : InstallerPhase

    data class Installing(
        val metadata: PackageMetadata,
        val sessionId: Int? = null,
        val progress: Float = 0f,
    ) : InstallerPhase

    data class PendingConfirmation(
        val metadata: PackageMetadata,
        val sessionId: Int,
    ) : InstallerPhase

    data class Success(
        val metadata: PackageMetadata?,
        val packageName: String?,
        val message: String?,
    ) : InstallerPhase

    data class Cancelled(
        val metadata: PackageMetadata?,
        val message: String,
    ) : InstallerPhase

    data class Failed(
        val metadata: PackageMetadata?,
        val message: String,
        val detail: String? = null,
        val statusCode: Int? = null,
    ) : InstallerPhase
}

@Immutable
data class InstallerUiState(
    val phase: InstallerPhase = InstallerPhase.Idle,
    val canRequestPackageInstalls: Boolean = false,
    val pendingConfirmIntent: Intent? = null,
    val activeSessionId: Int? = null,
)
