package com.example.alambique.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.DocumentsContract
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.alambique.data.local.OutputFolderPreferences
import com.example.alambique.domain.model.ExtractionResult
import com.example.alambique.domain.model.InstalledApp
import com.example.alambique.domain.repository.AppRepository
import com.example.alambique.domain.usecase.ApkFileNameFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class AndroidAppRepository(
    context: Context,
) : AppRepository {
    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val contentResolver = appContext.contentResolver
    private val folderPreferences = OutputFolderPreferences(appContext)

    // Caché en memoria de etiquetas por paquete + última actualización
    private val labelCache = ConcurrentHashMap<String, String>()

    override suspend fun getInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val startMs = SystemClock.elapsedRealtime()
        val packages = getInstalledPackagesCompat()
        val packageFetchMs = SystemClock.elapsedRealtime() - startMs

        val chunkSize = (packages.size / LABEL_LOAD_WORKERS).coerceAtLeast(1)
        val apps = coroutineScope {
            packages.chunked(chunkSize).map { chunk ->
                async(Dispatchers.IO) {
                    chunk.mapNotNull(::mapPackageInfo)
                }
            }.awaitAll().flatten()
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

        val totalMs = SystemClock.elapsedRealtime() - startMs
        Log.d(
            PERF_TAG,
            "Loaded ${apps.size} apps in ${totalMs}ms (pm=${packageFetchMs}ms, workers=$LABEL_LOAD_WORKERS)",
        )
        apps
    }

    private fun mapPackageInfo(packageInfo: PackageInfo): InstalledApp? {
        val appInfo = packageInfo.applicationInfo ?: return null
        val sourceDir = appInfo.sourceDir ?: return null
        val splitDirs = appInfo.splitSourceDirs
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val cacheKey = "${packageInfo.packageName}:${packageInfo.lastUpdateTime}"
        val displayName = labelCache.getOrPut(cacheKey) {
            try {
                packageManager.getApplicationLabel(appInfo).toString().trim()
            } catch (_: Exception) {
                ""
            }.ifEmpty { packageInfo.packageName }
        }
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

        return InstalledApp(
            name = displayName,
            packageName = packageInfo.packageName,
            versionName = packageInfo.versionName,
            versionCode = getVersionCodeCompat(packageInfo),
            sourceDir = sourceDir,
            splitSourceDirs = splitDirs,
            isSystemApp = isSystem,
        )
    }

    override suspend fun loadAppIcon(packageName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val drawable = packageManager.getApplicationIcon(packageName)
            drawable.toBoundedBitmap(ICON_SIZE_PX).asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun getSavedOutputTreeUri(): Uri? = withContext(Dispatchers.IO) {
        val saved = folderPreferences.getTreeUri() ?: return@withContext null
        val hasPersistedPermission = contentResolver.persistedUriPermissions.any { permission ->
            permission.uri == saved &&
                permission.isReadPermission &&
                permission.isWritePermission
        }
        if (hasPersistedPermission) {
            saved
        } else {
            folderPreferences.clearTreeUri()
            null
        }
    }

    override suspend fun saveOutputTreeUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            contentResolver.takePersistableUriPermission(uri, flags)
            folderPreferences.saveTreeUri(uri)
        }
    }

    override suspend fun clearSavedOutputTreeUri() = withContext(Dispatchers.IO) {
        folderPreferences.clearTreeUri()
    }

    override suspend fun hasSeenSplitNotice(): Boolean = withContext(Dispatchers.IO) {
        folderPreferences.hasSeenSplitNotice()
    }

    override suspend fun markSplitNoticeSeen() = withContext(Dispatchers.IO) {
        folderPreferences.markSplitNoticeSeen()
    }

    override suspend fun extractApk(app: InstalledApp, treeUri: Uri): ExtractionResult =
        withContext(Dispatchers.IO) {
            val allSourceFiles = buildList {
                add(File(app.sourceDir))
                app.splitSourceDirs.forEach { add(File(it)) }
            }

            val unreadable = allSourceFiles.firstOrNull { !it.exists() || !it.canRead() }
            if (unreadable != null) {
                return@withContext ExtractionResult.Error(
                    message = "No se puede leer el archivo ${unreadable.name} de ${app.name}.",
                )
            }

            val isSplitBundle = app.isSplitApk
            val fileName = ApkFileNameFormatter.format(app)
            val mimeType = if (isSplitBundle) APKS_MIME_TYPE else APK_MIME_TYPE
            var createdDocumentUri: Uri? = null

            try {
                val parentDocumentUri = DocumentsContract.buildDocumentUriUsingTree(
                    treeUri,
                    DocumentsContract.getTreeDocumentId(treeUri),
                )
                createdDocumentUri = DocumentsContract.createDocument(
                    contentResolver,
                    parentDocumentUri,
                    mimeType,
                    fileName,
                ) ?: return@withContext ExtractionResult.Error(
                    message = "No se pudo crear el archivo de destino en la carpeta seleccionada.",
                    needsFolderRepick = true,
                )

                val outputStream = contentResolver.openOutputStream(createdDocumentUri)
                    ?: run {
                        tryDeleteDocument(createdDocumentUri)
                        return@withContext ExtractionResult.Error(
                            message = "No se pudo abrir el archivo destino para escritura.",
                        )
                    }

                if (isSplitBundle) {
                    writeStoredZipBundle(allSourceFiles, outputStream)
                } else {
                    FileInputStream(allSourceFiles.first()).use { input ->
                        outputStream.use { output ->
                            input.copyTo(output, bufferSize = STREAM_BUFFER_SIZE)
                        }
                    }
                }

                ExtractionResult.Success(
                    appName = app.name,
                    fileName = fileName,
                    isSplitBundle = isSplitBundle,
                    apkCount = allSourceFiles.size,
                )
            } catch (_: SecurityException) {
                createdDocumentUri?.let(::tryDeleteDocument)
                folderPreferences.clearTreeUri()
                ExtractionResult.Error(
                    message = "Se perdió el permiso sobre la carpeta destino. Selecciónala nuevamente.",
                    needsFolderRepick = true,
                )
            } catch (e: IOException) {
                createdDocumentUri?.let(::tryDeleteDocument)
                ExtractionResult.Error(
                    message = "Error de lectura/escritura al extraer ${app.name}: ${e.localizedMessage ?: "error desconocido"}.",
                )
            } catch (e: Exception) {
                createdDocumentUri?.let(::tryDeleteDocument)
                ExtractionResult.Error(
                    message = "No se pudo extraer ${app.name}: ${e.localizedMessage ?: "error desconocido"}.",
                )
            }
        }

    /**
     * Empaqueta base.apk y todos los split_*.apk en un ZIP sin recompresión (STORED),
     * preservando las firmas originales byte a byte.
     */
    private fun writeStoredZipBundle(
        sourceFiles: List<File>,
        outputStream: java.io.OutputStream,
    ) {
        val usedNames = mutableSetOf<String>()
        val buffer = ByteArray(STREAM_BUFFER_SIZE)

        ZipOutputStream(BufferedOutputStream(outputStream, STREAM_BUFFER_SIZE)).use { zipOut ->
            sourceFiles.forEachIndexed { index, file ->
                val baseEntryName = if (index == 0) "base.apk" else file.name
                val entryName = uniqueEntryName(baseEntryName, usedNames)
                val crc32 = computeCrc32(file, buffer)
                val entry = ZipEntry(entryName).apply {
                    method = ZipEntry.STORED
                    size = file.length()
                    compressedSize = file.length()
                    crc = crc32
                }
                zipOut.putNextEntry(entry)
                FileInputStream(file).use { input ->
                    var read = input.read(buffer)
                    while (read != -1) {
                        zipOut.write(buffer, 0, read)
                        read = input.read(buffer)
                    }
                }
                zipOut.closeEntry()
            }
        }
    }

    private fun computeCrc32(file: File, buffer: ByteArray): Long {
        val crc = CRC32()
        FileInputStream(file).use { input ->
            var read = input.read(buffer)
            while (read != -1) {
                crc.update(buffer, 0, read)
                read = input.read(buffer)
            }
        }
        return crc.value
    }

    private fun uniqueEntryName(candidate: String, usedNames: MutableSet<String>): String {
        if (usedNames.add(candidate)) return candidate
        val stem = candidate.removeSuffix(".apk")
        var suffix = 2
        while (true) {
            val next = "${stem}_$suffix.apk"
            if (usedNames.add(next)) return next
            suffix++
        }
    }

    private fun tryDeleteDocument(uri: Uri) {
        try {
            DocumentsContract.deleteDocument(contentResolver, uri)
        } catch (_: Exception) {
            // Limpieza de mejor esfuerzo sobre un archivo incompleto
        }
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackagesCompat(): List<PackageInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
        } else {
            packageManager.getInstalledPackages(0)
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

    private companion object {
        const val PERF_TAG = "AlambiquePerf"
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        const val APKS_MIME_TYPE = "application/octet-stream"
        const val STREAM_BUFFER_SIZE = 16 * 1024
        const val ICON_SIZE_PX = 128
        const val LABEL_LOAD_WORKERS = 4
    }
}
