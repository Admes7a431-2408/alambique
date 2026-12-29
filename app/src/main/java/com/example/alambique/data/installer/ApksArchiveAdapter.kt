package com.example.alambique.data.installer

import com.example.alambique.domain.installer.PackageFormat
import com.example.alambique.domain.installer.PackageValidationResult
import java.io.File
import java.util.zip.ZipFile

/**
 * Adaptador para paquetes .apks generados por Alambique (`base.apk` + `split_*.apk`)
 * y por Bundletool (`splits/base-master.apk`, `splits/base-*.apk`, etc.).
 */
class ApksArchiveAdapter : ArchiveAdapter {
    override val format: PackageFormat = PackageFormat.APKS

    override fun supports(fileName: String, magicHeader: ByteArray): Boolean {
        return ArchiveValidationPolicy.detectFormatFromFileName(fileName) == PackageFormat.APKS &&
            ArchiveValidationPolicy.hasZipMagicBytes(magicHeader)
    }

    override fun listApkEntries(archiveFile: File, limits: ArchiveLimits): Result<List<RawArchiveEntry>> {
        return runCatching {
            val allEntries = mutableListOf<RawArchiveEntry>()
            ZipFile(archiveFile).use { zip ->
                val enumeration = zip.entries()
                while (enumeration.hasMoreElements()) {
                    val entry = enumeration.nextElement()
                    allEntries.add(
                        RawArchiveEntry(
                            name = entry.name,
                            sizeBytes = entry.size.coerceAtLeast(0L),
                            isDirectory = entry.isDirectory,
                        ),
                    )
                    if (allEntries.size > limits.maxEntryCount) {
                        throw ArchiveValidationException(
                            PackageValidationResult.Invalid(
                                com.example.alambique.domain.installer.PackageValidationIssue(
                                    code = com.example.alambique.domain.installer.PackageValidationCode.TOO_MANY_ENTRIES,
                                    message = "El paquete contiene demasiadas entradas.",
                                    detail = "Límite máximo permitido: ${limits.maxEntryCount}.",
                                ),
                            ),
                        )
                    }
                }
            }

            val validation = ArchiveValidationPolicy.validateBundleEntries(allEntries, limits)
            if (validation !is PackageValidationResult.Valid) {
                throw ArchiveValidationException(validation)
            }

            allEntries
                .filter { !it.isDirectory && ArchiveValidationPolicy.isApkEntryName(it.name) }
                .sortedWith(
                    compareByDescending<RawArchiveEntry> {
                        ArchiveValidationPolicy.isLikelyBaseApkName(it.name)
                    }.thenBy { it.name },
                )
        }
    }
}

class ArchiveValidationException(
    val validation: PackageValidationResult,
) : Exception(
    when (validation) {
        is PackageValidationResult.Invalid -> validation.issue.message
        is PackageValidationResult.Unsupported -> validation.message
        PackageValidationResult.Valid -> ""
    },
)
