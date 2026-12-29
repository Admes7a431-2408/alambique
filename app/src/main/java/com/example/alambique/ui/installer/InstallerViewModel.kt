package com.example.alambique.ui.installer

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alambique.data.installer.AndroidPackageInstaller
import com.example.alambique.domain.installer.InstallRequest
import com.example.alambique.domain.installer.InstallResult
import com.example.alambique.domain.installer.InstallerRepository
import com.example.alambique.domain.installer.PackageMetadata
import com.example.alambique.domain.installer.PackageValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class InstallerViewModel(
    application: Application,
    private val repository: InstallerRepository,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(
        InstallerUiState(
            canRequestPackageInstalls = repository.canRequestPackageInstalls(),
        ),
    )
    val uiState: StateFlow<InstallerUiState> = _uiState.asStateFlow()

    private var lastMetadata: PackageMetadata? = null

    init {
        viewModelScope.launch {
            repository.installEvents.collect { event ->
                handleInstallEvent(event)
            }
        }
    }

    fun refreshPermissionStatus() {
        val allowed = repository.canRequestPackageInstalls()
        _uiState.update { state ->
            val updatedPhase = when (val phase = state.phase) {
                is InstallerPhase.Ready -> phase.copy(canInstall = allowed)
                else -> phase
            }
            state.copy(
                canRequestPackageInstalls = allowed,
                phase = updatedPhase,
            )
        }
    }

    fun onPackageSelected(uri: Uri?) {
        if (uri == null) return
        _uiState.update {
            it.copy(
                phase = InstallerPhase.Inspecting(),
                pendingConfirmIntent = null,
                activeSessionId = null,
            )
        }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.inspectPackage(uri)
            }
            val allowed = repository.canRequestPackageInstalls()

            result.fold(
                onSuccess = { metadata ->
                    lastMetadata = metadata
                    val nextPhase = when (val validation = metadata.validation) {
                        is PackageValidationResult.Valid -> InstallerPhase.Ready(
                            metadata = metadata,
                            canInstall = allowed,
                        )

                        is PackageValidationResult.Unsupported -> InstallerPhase.Unsupported(
                            metadata = metadata,
                            format = validation.format,
                            message = validation.message,
                        )

                        is PackageValidationResult.Invalid -> InstallerPhase.Invalid(
                            metadata = metadata,
                            message = validation.issue.message,
                            detail = validation.issue.detail,
                        )
                    }
                    _uiState.update {
                        it.copy(
                            phase = nextPhase,
                            canRequestPackageInstalls = allowed,
                            pendingConfirmIntent = null,
                            activeSessionId = null,
                        )
                    }
                },
                onFailure = { error ->
                    lastMetadata = null
                    _uiState.update {
                        it.copy(
                            phase = InstallerPhase.Invalid(
                                metadata = null,
                                message = error.message
                                    ?: "No se pudo inspeccionar el archivo seleccionado.",
                            ),
                            canRequestPackageInstalls = allowed,
                            pendingConfirmIntent = null,
                            activeSessionId = null,
                        )
                    }
                },
            )
        }
    }

    fun onInstallClicked() {
        val metadata = currentMetadata() ?: return
        val allowed = repository.canRequestPackageInstalls()
        if (!allowed) {
            _uiState.update {
                it.copy(
                    canRequestPackageInstalls = false,
                    phase = InstallerPhase.Ready(
                        metadata = metadata,
                        canInstall = false,
                    ),
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                canRequestPackageInstalls = true,
                phase = InstallerPhase.Installing(metadata = metadata),
                pendingConfirmIntent = null,
            )
        }

        viewModelScope.launch {
            val request = InstallRequest(
                sourceUri = metadata.sourceUri,
                expectedPackageName = metadata.packageName,
                expectedVersionCode = metadata.versionCode,
                metadata = metadata,
            )
            val result = withContext(Dispatchers.IO) {
                repository.startInstall(request)
            }
            handleInstallEvent(result)
        }
    }

    fun onConfirmIntentLaunched() {
        _uiState.update { it.copy(pendingConfirmIntent = null) }
    }

    fun onConfirmIntentLaunchFailed(message: String) {
        val sessionId = _uiState.value.activeSessionId
        if (sessionId != null) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.abandonSession(sessionId)
            }
        }
        _uiState.update {
            it.copy(
                pendingConfirmIntent = null,
                activeSessionId = null,
                phase = InstallerPhase.Failed(
                    metadata = lastMetadata,
                    message = message,
                ),
            )
        }
    }

    fun onCancelInstall() {
        val sessionId = _uiState.value.activeSessionId
        if (sessionId != null) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.abandonSession(sessionId)
            }
        }
        _uiState.update {
            it.copy(
                pendingConfirmIntent = null,
                activeSessionId = null,
                phase = InstallerPhase.Cancelled(
                    metadata = lastMetadata,
                    message = "Instalación cancelada por el usuario.",
                ),
            )
        }
    }

    fun onReset() {
        val sessionId = _uiState.value.activeSessionId
        if (sessionId != null) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.abandonSession(sessionId)
            }
        }
        repository.clearStagedCache()
        lastMetadata = null
        _uiState.update {
            InstallerUiState(
                canRequestPackageInstalls = repository.canRequestPackageInstalls(),
            )
        }
    }

    private fun handleInstallEvent(event: InstallResult) {
        val metadata = lastMetadata
        when (event) {
            is InstallResult.Inspecting -> {
                _uiState.update {
                    it.copy(phase = InstallerPhase.Inspecting(fileName = event.fileName))
                }
            }

            is InstallResult.Installing -> {
                if (metadata != null) {
                    _uiState.update {
                        it.copy(
                            activeSessionId = event.sessionId,
                            phase = InstallerPhase.Installing(
                                metadata = metadata,
                                sessionId = event.sessionId,
                                progress = event.progress,
                            ),
                        )
                    }
                }
            }

            is InstallResult.PendingUserAction -> {
                if (metadata != null) {
                    _uiState.update {
                        it.copy(
                            activeSessionId = event.sessionId,
                            pendingConfirmIntent = event.confirmIntent,
                            phase = InstallerPhase.PendingConfirmation(
                                metadata = metadata,
                                sessionId = event.sessionId,
                            ),
                        )
                    }
                }
            }

            is InstallResult.Success -> {
                _uiState.update {
                    it.copy(
                        activeSessionId = null,
                        pendingConfirmIntent = null,
                        phase = InstallerPhase.Success(
                            metadata = metadata,
                            packageName = event.packageName ?: metadata?.packageName,
                            message = event.message,
                        ),
                    )
                }
            }

            is InstallResult.Cancelled -> {
                _uiState.update {
                    it.copy(
                        activeSessionId = null,
                        pendingConfirmIntent = null,
                        phase = InstallerPhase.Cancelled(
                            metadata = metadata,
                            message = event.message,
                        ),
                    )
                }
            }

            is InstallResult.PermissionRequired -> {
                if (metadata != null) {
                    _uiState.update {
                        it.copy(
                            canRequestPackageInstalls = false,
                            activeSessionId = null,
                            pendingConfirmIntent = null,
                            phase = InstallerPhase.Ready(
                                metadata = metadata,
                                canInstall = false,
                            ),
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            canRequestPackageInstalls = false,
                            activeSessionId = null,
                            pendingConfirmIntent = null,
                        )
                    }
                }
            }

            is InstallResult.Failure -> {
                _uiState.update {
                    it.copy(
                        activeSessionId = null,
                        pendingConfirmIntent = null,
                        phase = InstallerPhase.Failed(
                            metadata = metadata,
                            message = event.message,
                            detail = event.detail,
                            statusCode = event.statusCode,
                        ),
                    )
                }
            }
        }
    }

    private fun currentMetadata(): PackageMetadata? = when (val phase = _uiState.value.phase) {
        is InstallerPhase.Ready -> phase.metadata
        is InstallerPhase.Cancelled -> phase.metadata
        is InstallerPhase.Failed -> phase.metadata
        else -> lastMetadata
    }

    override fun onCleared() {
        repository.clearStagedCache()
        super.onCleared()
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(InstallerViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    val installer = AndroidPackageInstaller(application.applicationContext)
                    return InstallerViewModel(application, installer) as T
                }
            }
    }
}
