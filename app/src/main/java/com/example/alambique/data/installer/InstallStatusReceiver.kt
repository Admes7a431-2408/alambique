package com.example.alambique.data.installer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.example.alambique.domain.installer.InstallResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Receptor no exportado de estados de PackageInstaller.
 * Publica los eventos en un Flow local del proceso para que la UI los observe.
 */
class InstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_STATUS) return

        val sessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val packageName = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)

        val result = when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = extractConfirmIntent(intent)
                if (confirmIntent != null) {
                    InstallResult.PendingUserAction(
                        sessionId = sessionId,
                        confirmIntent = confirmIntent,
                    )
                } else {
                    InstallResult.Failure(
                        sessionId = sessionId,
                        statusCode = status,
                        message = "No se pudo abrir la confirmación de instalación del sistema.",
                        detail = statusMessage,
                    )
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                InstallResult.Success(
                    sessionId = sessionId,
                    packageName = packageName,
                    message = "Instalación completada correctamente.",
                )
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                InstallResult.Cancelled(
                    sessionId = sessionId,
                    message = "Instalación cancelada por el usuario.",
                )
            }

            PackageInstaller.STATUS_FAILURE_BLOCKED -> {
                InstallResult.Failure(
                    sessionId = sessionId,
                    statusCode = status,
                    message = "El sistema bloqueó la instalación de este paquete.",
                    detail = statusMessage,
                )
            }

            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                InstallResult.Failure(
                    sessionId = sessionId,
                    statusCode = status,
                    message = "La app entra en conflicto con otra instalación existente (firma o versión incompatible).",
                    detail = statusMessage,
                )
            }

            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                InstallResult.Failure(
                    sessionId = sessionId,
                    statusCode = status,
                    message = "Este paquete no es compatible con este dispositivo.",
                    detail = statusMessage,
                )
            }

            PackageInstaller.STATUS_FAILURE_INVALID -> {
                InstallResult.Failure(
                    sessionId = sessionId,
                    statusCode = status,
                    message = "El paquete APK/APKS es inválido o está dañado.",
                    detail = statusMessage,
                )
            }

            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                InstallResult.Failure(
                    sessionId = sessionId,
                    statusCode = status,
                    message = "No hay espacio suficiente para completar la instalación.",
                    detail = statusMessage,
                )
            }

            PackageInstaller.STATUS_FAILURE_TIMEOUT -> {
                InstallResult.Failure(
                    sessionId = sessionId,
                    statusCode = status,
                    message = "La instalación tardó demasiado y expiró.",
                    detail = statusMessage,
                )
            }

            else -> {
                InstallResult.Failure(
                    sessionId = sessionId,
                    statusCode = status,
                    message = "No se pudo completar la instalación.",
                    detail = statusMessage,
                )
            }
        }

        publish(result)
    }

    @Suppress("DEPRECATION")
    private fun extractConfirmIntent(intent: Intent): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "com.example.alambique.action.INSTALL_STATUS"

        private val _events = MutableSharedFlow<InstallResult>(extraBufferCapacity = 16)
        val events: SharedFlow<InstallResult> = _events.asSharedFlow()

        fun publish(result: InstallResult) {
            _events.tryEmit(result)
        }
    }
}
