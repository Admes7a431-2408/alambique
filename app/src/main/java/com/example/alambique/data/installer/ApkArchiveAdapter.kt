package com.example.alambique.data.installer

import com.example.alambique.domain.installer.PackageFormat
import java.io.File

class ApkArchiveAdapter : ArchiveAdapter {
    override val format: PackageFormat = PackageFormat.APK

    override fun supports(fileName: String, magicHeader: ByteArray): Boolean {
        return ArchiveValidationPolicy.detectFormatFromFileName(fileName) == PackageFormat.APK &&
            ArchiveValidationPolicy.hasZipMagicBytes(magicHeader)
    }

    override fun listApkEntries(archiveFile: File, limits: ArchiveLimits): Result<List<RawArchiveEntry>> {
        if (!archiveFile.exists() || !archiveFile.canRead()) {
            return Result.failure(IllegalArgumentException("No se puede leer el archivo APK."))
        }
        val size = archiveFile.length()
        if (size <= 0L) {
            return Result.failure(IllegalArgumentException("El archivo APK está vacío."))
        }
        if (size > limits.maxSingleEntryBytes) {
            return Result.failure(IllegalArgumentException("El archivo APK supera el tamaño máximo permitido."))
        }
        return Result.success(
            listOf(
                RawArchiveEntry(
                    name = archiveFile.name.ifBlank { "base.apk" },
                    sizeBytes = size,
                    isDirectory = false,
                ),
            ),
        )
    }
}
