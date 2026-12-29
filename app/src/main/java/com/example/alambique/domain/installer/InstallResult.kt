package com.example.alambique.domain.installer

import android.content.Intent
import androidx.compose.runtime.Immutable

@Immutable
sealed interface InstallResult {
    data class Inspecting(val fileName: String) : InstallResult

    data class Installing(
        val sessionId: Int,
        val progress: Float = 0f,
    ) : InstallResult

    data class PendingUserAction(
        val sessionId: Int,
        val confirmIntent: Intent,
    ) : InstallResult

    data class Success(
        val sessionId: Int,
        val packageName: String? = null,
        val message: String? = null,
    ) : InstallResult

    data class Cancelled(
        val sessionId: Int,
        val message: String = "Instalación cancelada por el usuario.",
    ) : InstallResult

    data class PermissionRequired(
        val message: String = "Alambique necesita permiso para instalar apps de fuentes desconocidas.",
    ) : InstallResult

    data class Failure(
        val sessionId: Int? = null,
        val statusCode: Int? = null,
        val message: String,
        val detail: String? = null,
    ) : InstallResult
}
