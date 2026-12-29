package com.example.alambique.data.installer

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.alambique.domain.installer.PackageEntryInfo
import com.example.alambique.domain.installer.PackageFormat
import com.example.alambique.domain.installer.PackageMetadata
import com.example.alambique.domain.installer.PackageValidationCode
import com.example.alambique.domain.installer.PackageValidationIssue
import com.example.alambique.domain.installer.PackageValidationResult
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipException
import java.util.zip.ZipFile

/**
 * Lee y valida metadatos de paquetes .apk y .apks sin modificar ni recomprimir APKs firmados.
 * Usa un directorio temporal en cacheDir que se limpia en finally al terminar la inspección.
 */
class PackageArchiveReader(
    context: Context,
    private val limits: ArchiveLimits = ArchiveLimits(),
    private val adapters: List<ArchiveAdapter> = listOf(
        ApkArchiveAdapter(),
        ApksArchiveAdapter(),
    ),
) {
    private val appContext = context.applicationContext
    private val contentResolver = appContext.contentResolver
    private val packageManager = appContext.packageManager
    private val stageRootDir = File(appContext.cacheDir, STAGE_DIR_NAME)

    fun resolveDisplayName(uri: Uri): String {
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0)
                        if (!name.isNullOrBlank()) return name
                    }
                }
        } catch (_: Exception) {
            // Fallback al último segmento del URI
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "paquete"
    }

    fun copyUriToTempFile(uri: Uri, targetDir: File, fileName: String): File {
        if (!targetDir.exists()) targetDir.mkdirs()
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
            .ifBlank { "package.bin" }
        val destination = File(targetDir, safeName)
        var totalWritten = 0L
        val buffer = ByteArray(STREAM_BUFFER_SIZE)

        val inputStream = contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("No se pudo abrir el archivo seleccionado.")

        inputStream.use { input ->
            FileOutputStream(destination).use { output ->
                var read = input.read(buffer)
                while (read != -1) {
                    totalWritten += read
                    if (totalWritten > limits.maxTotalUncompressedBytes) {
                        throw ArchiveValidationException(
                            PackageValidationResult.Invalid(
                                PackageValidationIssue(
                                    code = PackageValidationCode.SIZE_LIMIT_EXCEEDED,
                                    message = "El archivo supera el tamaño máximo permitido.",
                                ),
                            ),
                        )
                    }
                    output.write(buffer, 0, read)
                    read = input.read(buffer)
                }
            }
        }
        return destination
    }

    fun readMetadata(uri: Uri): Result<PackageMetadata> {
        val fileName = resolveDisplayName(uri)
        val detectedFormat = ArchiveValidationPolicy.detectFormatFromFileName(fileName)

        if (detectedFormat == PackageFormat.XAPK ||
            detectedFormat == PackageFormat.APKM ||
            detectedFormat == PackageFormat.ZIP
        ) {
            val unsupported = ArchiveValidationPolicy.unsupportedFormatResult(detectedFormat)
            return Result.success(
                metadataForFailure(
                    uri = uri,
                    fileName = fileName,
                    format = detectedFormat,
                    sizeBytes = queryFileSize(uri),
                    validation = unsupported,
                ),
            )
        }

        if (detectedFormat == PackageFormat.UNKNOWN) {
            return Result.success(
                metadataForFailure(
                    uri = uri,
                    fileName = fileName,
                    format = PackageFormat.UNKNOWN,
                    sizeBytes = queryFileSize(uri),
                    validation = ArchiveValidationPolicy.unsupportedFormatResult(PackageFormat.UNKNOWN),
                ),
            )
        }

        val sessionStageDir = File(stageRootDir, UUID.randomUUID().toString())
        return try {
            val stagedArchive = copyUriToTempFile(uri, sessionStageDir, fileName)
            val totalSize = stagedArchive.length()
            if (totalSize <= 0L) {
                return Result.success(
                    metadataForFailure(
                        uri = uri,
                        fileName = fileName,
                        format = detectedFormat,
                        sizeBytes = 0L,
                        validation = PackageValidationResult.Invalid(
                            PackageValidationIssue(
                                code = PackageValidationCode.EMPTY_FILE,
                                message = "El archivo seleccionado está vacío.",
                            ),
                        ),
                    ),
                )
            }

            val magicHeader = readMagicHeader(stagedArchive)
            val adapter = adapters.firstOrNull { it.supports(fileName, magicHeader) }
            if (adapter == null) {
                return Result.success(
                    metadataForFailure(
                        uri = uri,
                        fileName = fileName,
                        format = detectedFormat,
                        sizeBytes = totalSize,
                        validation = PackageValidationResult.Invalid(
                            PackageValidationIssue(
                                code = PackageValidationCode.CORRUPT_ARCHIVE,
                                message = "El archivo no es un contenedor APK/ZIP válido o está dañado.",
                            ),
                        ),
                    ),
                )
            }

            when (adapter.format) {
                PackageFormat.APK -> inspectSingleApk(uri, fileName, stagedArchive, totalSize)
                PackageFormat.APKS -> inspectApksBundle(uri, fileName, stagedArchive, sessionStageDir, adapter, totalSize)
                else -> Result.success(
                    metadataForFailure(
                        uri = uri,
                        fileName = fileName,
                        format = adapter.format,
                        sizeBytes = totalSize,
                        validation = ArchiveValidationPolicy.unsupportedFormatResult(adapter.format),
                    ),
                )
            }
        } catch (e: ArchiveValidationException) {
            Result.success(
                metadataForFailure(
                    uri = uri,
                    fileName = fileName,
                    format = detectedFormat,
                    sizeBytes = queryFileSize(uri),
                    validation = e.validation,
                ),
            )
        } catch (_: ZipException) {
            Result.success(
                metadataForFailure(
                    uri = uri,
                    fileName = fileName,
                    format = detectedFormat,
                    sizeBytes = queryFileSize(uri),
                    validation = PackageValidationResult.Invalid(
                        PackageValidationIssue(
                            code = PackageValidationCode.CORRUPT_ARCHIVE,
                            message = "El archivo comprimido está dañado o no se puede leer.",
                        ),
                    ),
                ),
            )
        } catch (_: SecurityException) {
            Result.success(
                metadataForFailure(
                    uri = uri,
                    fileName = fileName,
                    format = detectedFormat,
                    sizeBytes = queryFileSize(uri),
                    validation = PackageValidationResult.Invalid(
                        PackageValidationIssue(
                            code = PackageValidationCode.UNREADABLE_FILE,
                            message = "No tienes permiso para leer el archivo seleccionado.",
                        ),
                    ),
                ),
            )
        } catch (e: Exception) {
            Result.success(
                metadataForFailure(
                    uri = uri,
                    fileName = fileName,
                    format = detectedFormat,
                    sizeBytes = queryFileSize(uri),
                    validation = PackageValidationResult.Invalid(
                        PackageValidationIssue(
                            code = PackageValidationCode.UNREADABLE_FILE,
                            message = "No se pudo inspeccionar el archivo seleccionado.",
                            detail = e.localizedMessage,
                        ),
                    ),
                ),
            )
        } finally {
            sessionStageDir.deleteRecursively()
        }
    }

    fun clearStagedCache() {
        stageRootDir.deleteRecursively()
    }

    private fun inspectSingleApk(
        uri: Uri,
        fileName: String,
        apkFile: File,
        totalSize: Long,
    ): Result<PackageMetadata> {
        val packageInfo = getArchivePackageInfo(apkFile.absolutePath)
            ?: return Result.success(
                metadataForFailure(
                    uri = uri,
                    fileName = fileName,
                    format = PackageFormat.APK,
                    sizeBytes = totalSize,
                    validation = PackageValidationResult.Invalid(
                        PackageValidationIssue(
                            code = PackageValidationCode.INVALID_APK_METADATA,
                            message = "No se pudieron leer los metadatos del APK. Puede estar corrupto.",
                        ),
                    ),
                ),
            )

        val appInfo = packageInfo.applicationInfo?.apply {
            sourceDir = apkFile.absolutePath
            publicSourceDir = apkFile.absolutePath
        }
        val appName = appInfo?.let {
            runCatching { packageManager.getApplicationLabel(it).toString().trim() }.getOrNull()
        }.orEmpty().ifBlank { packageInfo.packageName }
        val icon = appInfo?.let { loadArchiveIcon(it) }
        val versionCode = getVersionCodeCompat(packageInfo)
        val signing = extractSigningSha256(packageInfo)
        val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo?.minSdkVersion else null

        val entry = PackageEntryInfo(
            entryName = fileName,
            sizeBytes = totalSize,
            isBaseApk = true,
            packageName = packageInfo.packageName,
            versionCode = versionCode,
            signingSha256 = signing,
        )

        return Result.success(
            PackageMetadata(
                sourceUri = uri,
                fileName = fileName,
                format = PackageFormat.APK,
                appName = appName,
                packageName = packageInfo.packageName,
                versionName = packageInfo.versionName,
                versionCode = versionCode,
                totalSizeBytes = totalSize,
                apkCount = 1,
                isSplitBundle = false,
                minSdkVersion = minSdk,
                signingSha256 = signing,
                entries = listOf(entry),
                icon = icon,
                validation = PackageValidationResult.Valid,
            ),
        )
    }

    private fun inspectApksBundle(
        uri: Uri,
        fileName: String,
        bundleFile: File,
        sessionStageDir: File,
        adapter: ArchiveAdapter,
        totalArchiveSize: Long,
    ): Result<PackageMetadata> {
        val rawApkEntries = adapter.listApkEntries(bundleFile, limits).getOrElse { error ->
            if (error is ArchiveValidationException) {
                return Result.success(
                    metadataForFailure(
                        uri = uri,
                        fileName = fileName,
                        format = PackageFormat.APKS,
                        sizeBytes = totalArchiveSize,
                        validation = error.validation,
                    ),
                )
            }
            throw error
        }

        val extractedDir = File(sessionStageDir, "splits").apply { mkdirs() }
        val inspectedEntries = mutableListOf<PackageEntryInfo>()
        var baseApkFile: File? = null
        var basePackageInfo: PackageInfo? = null
        var totalUncompressedBytes = 0L

        ZipFile(bundleFile).use { zip ->
            rawApkEntries.forEachIndexed { index, raw ->
                val zipEntry = zip.getEntry(raw.name)
                    ?: throw ZipException("Entrada no encontrada: ${raw.name}")
                val targetFile = File(extractedDir, "entry_$index.apk")
                var written = 0L
                val buffer = ByteArray(STREAM_BUFFER_SIZE)

                zip.getInputStream(zipEntry).use { input ->
                    FileOutputStream(targetFile).use { output ->
                        var read = input.read(buffer)
                        while (read != -1) {
                            written += read
                            if (written > limits.maxSingleEntryBytes) {
                                throw ArchiveValidationException(
                                    PackageValidationResult.Invalid(
                                        PackageValidationIssue(
                                            code = PackageValidationCode.SIZE_LIMIT_EXCEEDED,
                                            message = "Un APK interno supera el tamaño máximo permitido.",
                                            detail = raw.name,
                                        ),
                                    ),
                                )
                            }
                            if (totalUncompressedBytes + written > limits.maxTotalUncompressedBytes) {
                                throw ArchiveValidationException(
                                    PackageValidationResult.Invalid(
                                        PackageValidationIssue(
                                            code = PackageValidationCode.SIZE_LIMIT_EXCEEDED,
                                            message = "El tamaño total descomprimido supera el límite permitido.",
                                        ),
                                    ),
                                )
                            }
                            output.write(buffer, 0, read)
                            read = input.read(buffer)
                        }
                    }
                }
                totalUncompressedBytes += written

                val info = getArchivePackageInfo(targetFile.absolutePath)
                val isBase = ArchiveValidationPolicy.isLikelyBaseApkName(raw.name) &&
                    basePackageInfo == null
                if (isBase && info != null) {
                    baseApkFile = targetFile
                    basePackageInfo = info
                }

                // Respaldo para splits puros de librerías nativas (p. ej. split_config.arm64_v8a.apk)
                // donde PackageManager.getPackageArchiveInfo() devuelve null en Android 16+.
                val fallbackManifest = if (info == null && !isBase) {
                    readFallbackManifest(targetFile)
                } else {
                    null
                }

                inspectedEntries.add(
                    PackageEntryInfo(
                        entryName = raw.name,
                        sizeBytes = written,
                        isBaseApk = isBase,
                        packageName = info?.packageName ?: fallbackManifest?.packageName,
                        versionCode = info?.let(::getVersionCodeCompat) ?: fallbackManifest?.versionCode,
                        signingSha256 = info?.let(::extractSigningSha256).orEmpty(),
                    ),
                )
            }
        }

        val consistency = ArchiveValidationPolicy.validateApkConsistency(inspectedEntries)
        val baseInfo = basePackageInfo
        val baseFile = baseApkFile
        val appInfo = if (baseInfo != null && baseFile != null) {
            baseInfo.applicationInfo?.apply {
                sourceDir = baseFile.absolutePath
                publicSourceDir = baseFile.absolutePath
            }
        } else {
            null
        }
        val appName = appInfo?.let {
            runCatching { packageManager.getApplicationLabel(it).toString().trim() }.getOrNull()
        }.orEmpty().ifBlank { baseInfo?.packageName ?: fileName }
        val icon = appInfo?.let { loadArchiveIcon(it) }
        val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo?.minSdkVersion else null

        return Result.success(
            PackageMetadata(
                sourceUri = uri,
                fileName = fileName,
                format = PackageFormat.APKS,
                appName = appName,
                packageName = baseInfo?.packageName.orEmpty(),
                versionName = baseInfo?.versionName,
                versionCode = baseInfo?.let(::getVersionCodeCompat) ?: -1L,
                totalSizeBytes = totalArchiveSize,
                apkCount = inspectedEntries.size,
                isSplitBundle = inspectedEntries.size > 1,
                minSdkVersion = minSdk,
                signingSha256 = baseInfo?.let(::extractSigningSha256).orEmpty(),
                entries = inspectedEntries,
                icon = icon,
                validation = consistency,
            ),
        )
    }

    private fun readFallbackManifest(apkFile: File): BinaryManifestInfo? {
        return try {
            ZipFile(apkFile).use { zip ->
                val manifestEntry = zip.getEntry("AndroidManifest.xml") ?: return null
                zip.getInputStream(manifestEntry).use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(4096)
                    var total = 0
                    var read = input.read(buffer)
                    while (read != -1) {
                        total += read
                        if (total > BinaryManifestReader.MAX_MANIFEST_BYTES) {
                            return null
                        }
                        output.write(buffer, 0, read)
                        read = input.read(buffer)
                    }
                    BinaryManifestReader.readManifestInfo(output.toByteArray())
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readMagicHeader(file: File): ByteArray {
        val header = ByteArray(4)
        val read = FileInputStream(file).use { it.read(header) }
        return if (read > 0) header.copyOf(read) else ByteArray(0)
    }

    private fun queryFileSize(uri: Uri): Long {
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else 0L
                } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    @Suppress("DEPRECATION")
    private fun getArchivePackageInfo(archivePath: String): PackageInfo? {
        return try {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageArchiveInfo(
                    archivePath,
                    PackageManager.PackageInfoFlags.of(flags.toLong()),
                )
            } else {
                packageManager.getPackageArchiveInfo(archivePath, flags)
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun getVersionCodeCompat(packageInfo: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            packageInfo.versionCode.toLong()
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSigningSha256(packageInfo: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = packageInfo.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            packageInfo.signatures
        } ?: return emptySet()

        val digest = MessageDigest.getInstance("SHA-256")
        return signatures.map { signature ->
            digest.digest(signature.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    private fun loadArchiveIcon(appInfo: android.content.pm.ApplicationInfo): ImageBitmap? {
        return runCatching {
            val drawable = packageManager.getApplicationIcon(appInfo)
            drawable.toBoundedBitmap(ICON_SIZE_PX).asImageBitmap()
        }.getOrNull()
    }

    private fun Drawable.toBoundedBitmap(maxSizePx: Int): Bitmap {
        if (this is BitmapDrawable && bitmap != null &&
            bitmap.width <= maxSizePx && bitmap.height <= maxSizePx
        ) {
            return bitmap
        }
        val targetWidth = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
        val targetHeight = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return bitmap
    }

    private fun metadataForFailure(
        uri: Uri,
        fileName: String,
        format: PackageFormat,
        sizeBytes: Long,
        validation: PackageValidationResult,
    ): PackageMetadata {
        return PackageMetadata(
            sourceUri = uri,
            fileName = fileName,
            format = format,
            appName = fileName,
            packageName = "",
            versionName = null,
            versionCode = -1L,
            totalSizeBytes = sizeBytes,
            apkCount = 0,
            isSplitBundle = false,
            validation = validation,
        )
    }

    companion object {
        const val STAGE_DIR_NAME = "installer_stage"
        private const val STREAM_BUFFER_SIZE = 16 * 1024
        private const val ICON_SIZE_PX = 128
    }
}
