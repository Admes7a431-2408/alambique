package com.example.alambique.data.installer

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import com.example.alambique.domain.installer.InstallRequest
import com.example.alambique.domain.installer.InstallResult
import com.example.alambique.domain.installer.InstallerRepository
import com.example.alambique.domain.installer.PackageFormat
import com.example.alambique.domain.installer.PackageMetadata
import com.example.alambique.domain.installer.PackageValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.zip.ZipFile

/**
 * Implementación nativa de InstallerRepository usando PackageInstaller.Session.
 * No modifica ni recomprime los APKs firmados y no requiere root ni Shizuku.
 */
class AndroidPackageInstaller(
    context: Context,
    private val limits: ArchiveLimits = ArchiveLimits(),
) : InstallerRepository {
    private val appContext = context.applicationContext
    private val contentResolver = appContext.contentResolver
    private val packageInstaller = appContext.packageManager.packageInstaller
    private val archiveReader = PackageArchiveReader(appContext, limits)
    private val apksAdapter = ApksArchiveAdapter()
    private val stageRootDir = File(appContext.cacheDir, PackageArchiveReader.STAGE_DIR_NAME)

    override val installEvents: Flow<InstallResult> = InstallStatusReceiver.events

    override fun canRequestPackageInstalls(): Boolean {
        return appContext.packageManager.canRequestPackageInstalls()
    }

    override suspend fun inspectPackage(uri: Uri): Result<PackageMetadata> =
        withContext(Dispatchers.IO) {
            archiveReader.readMetadata(uri)
        }

    override suspend fun startInstall(request: InstallRequest): InstallResult =
        withContext(Dispatchers.IO) {
            if (!canRequestPackageInstalls()) {
                return@withContext InstallResult.PermissionRequired()
            }

            val metadata = request.metadata ?: archiveReader.readMetadata(request.sourceUri)
                .getOrElse { error ->
                    return@withContext InstallResult.Failure(
                        message = "No se pudo leer el paquete antes de instalar.",
                        detail = error.localizedMessage,
                    )
                }

            when (val validation = metadata.validation) {
                is PackageValidationResult.Unsupported -> {
                    return@withContext InstallResult.Failure(message = validation.message)
                }

                is PackageValidationResult.Invalid -> {
                    return@withContext InstallResult.Failure(
                        message = validation.issue.message,
                        detail = validation.issue.detail,
                    )
                }

                PackageValidationResult.Valid -> Unit
            }

            val expectedPackage = request.expectedPackageName ?: metadata.packageName.takeIf { it.isNotBlank() }
            var sessionId = -1
            var session: PackageInstaller.Session? = null
            val sessionStageDir = File(stageRootDir, "install_${UUID.randomUUID()}")

            try {
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    if (!expectedPackage.isNullOrBlank()) {
                        setAppPackageName(expectedPackage)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                    }
                }

                sessionId = packageInstaller.createSession(params)
                session = packageInstaller.openSession(sessionId)

                when (metadata.format) {
                    PackageFormat.APK -> streamSingleApkToSession(request.sourceUri, metadata, session)
                    PackageFormat.APKS -> streamApksBundleToSession(request.sourceUri, metadata, sessionStageDir, session)
                    else -> {
                        safeAbandon(sessionId)
                        return@withContext InstallResult.Failure(
                            message = "Formato no compatible: ${metadata.format.displayName}.",
                        )
                    }
                }

                val callbackIntent = Intent(appContext, InstallStatusReceiver::class.java).apply {
                    action = InstallStatusReceiver.ACTION_INSTALL_STATUS
                    setPackage(appContext.packageName)
                }
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    sessionId,
                    callbackIntent,
                    flags,
                )

                val installing = InstallResult.Installing(sessionId = sessionId, progress = 1f)
                InstallStatusReceiver.publish(installing)
                session.commit(pendingIntent.intentSender)
                installing
            } catch (e: ArchiveValidationException) {
                if (sessionId >= 0) safeAbandon(sessionId)
                val msg = when (val v = e.validation) {
                    is PackageValidationResult.Invalid -> v.issue.message
                    is PackageValidationResult.Unsupported -> v.message
                    PackageValidationResult.Valid -> "Error al validar el paquete."
                }
                InstallResult.Failure(sessionId = sessionId.takeIf { it >= 0 }, message = msg)
            } catch (e: SecurityException) {
                if (sessionId >= 0) safeAbandon(sessionId)
                InstallResult.Failure(
                    sessionId = sessionId.takeIf { it >= 0 },
                    message = "El sistema denegó el acceso para iniciar la instalación.",
                    detail = e.localizedMessage,
                )
            } catch (e: Exception) {
                if (sessionId >= 0) safeAbandon(sessionId)
                InstallResult.Failure(
                    sessionId = sessionId.takeIf { it >= 0 },
                    message = "Error al preparar la sesión de instalación.",
                    detail = e.localizedMessage,
                )
            } finally {
                try {
                    session?.close()
                } catch (_: Exception) {
                    // Cierre de mejor esfuerzo
                }
                sessionStageDir.deleteRecursively()
            }
        }

    override suspend fun abandonSession(sessionId: Int) = withContext(Dispatchers.IO) {
        if (sessionId >= 0) {
            safeAbandon(sessionId)
        }
    }

    override fun clearStagedCache() {
        archiveReader.clearStagedCache()
    }

    private fun streamSingleApkToSession(
        uri: Uri,
        metadata: PackageMetadata,
        session: PackageInstaller.Session,
    ) {
        val sizeBytes = if (metadata.totalSizeBytes > 0L) metadata.totalSizeBytes else -1L
        val inputStream = contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("No se pudo abrir el APK para instalar.")

        inputStream.use { input ->
            session.openWrite("base.apk", 0L, sizeBytes).use { output ->
                val buffer = ByteArray(STREAM_BUFFER_SIZE)
                var read = input.read(buffer)
                while (read != -1) {
                    output.write(buffer, 0, read)
                    read = input.read(buffer)
                }
                session.fsync(output)
            }
        }
    }

    private fun streamApksBundleToSession(
        uri: Uri,
        metadata: PackageMetadata,
        sessionStageDir: File,
        session: PackageInstaller.Session,
    ) {
        val bundleFile = archiveReader.copyUriToTempFile(uri, sessionStageDir, metadata.fileName)
        val rawEntries = apksAdapter.listApkEntries(bundleFile, limits).getOrThrow()

        var totalWritten = 0L
        ZipFile(bundleFile).use { zip ->
            rawEntries.forEachIndexed { index, raw ->
                val zipEntry = zip.getEntry(raw.name)
                    ?: throw IllegalStateException("Entrada no encontrada en el .apks: ${raw.name}")
                val sessionEntryName = sanitizeSessionEntryName(raw.name, index)
                val declaredSize = if (raw.sizeBytes > 0L) raw.sizeBytes else -1L
                var entryWritten = 0L

                zip.getInputStream(zipEntry).use { input ->
                    session.openWrite(sessionEntryName, 0L, declaredSize).use { output ->
                        val buffer = ByteArray(STREAM_BUFFER_SIZE)
                        var read = input.read(buffer)
                        while (read != -1) {
                            entryWritten += read
                            if (entryWritten > limits.maxSingleEntryBytes ||
                                totalWritten + entryWritten > limits.maxTotalUncompressedBytes
                            ) {
                                throw ArchiveValidationException(
                                    PackageValidationResult.Invalid(
                                        com.example.alambique.domain.installer.PackageValidationIssue(
                                            code = com.example.alambique.domain.installer.PackageValidationCode.SIZE_LIMIT_EXCEEDED,
                                            message = "El tamaño descomprimido del paquete supera el límite permitido.",
                                            detail = raw.name,
                                        ),
                                    ),
                                )
                            }
                            output.write(buffer, 0, read)
                            read = input.read(buffer)
                        }
                        session.fsync(output)
                    }
                }
                totalWritten += entryWritten
            }
        }
    }

    private fun sanitizeSessionEntryName(entryName: String, index: Int): String {
        val simpleName = entryName.substringAfterLast('/')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return if (simpleName.endsWith(".apk", ignoreCase = true) && simpleName.isNotBlank()) {
            simpleName
        } else {
            "split_$index.apk"
        }
    }

    private fun safeAbandon(sessionId: Int) {
        try {
            packageInstaller.abandonSession(sessionId)
        } catch (_: Exception) {
            // La sesión pudo haber sido cerrada o expirada por el sistema
        }
    }

    private companion object {
        const val STREAM_BUFFER_SIZE = 16 * 1024
    }
}
