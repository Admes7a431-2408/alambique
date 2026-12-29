package com.example.alambique.data.installer

import com.example.alambique.domain.installer.PackageEntryInfo
import com.example.alambique.domain.installer.PackageFormat
import com.example.alambique.domain.installer.PackageValidationCode
import com.example.alambique.domain.installer.PackageValidationIssue
import com.example.alambique.domain.installer.PackageValidationResult
import java.util.Locale

data class ArchiveLimits(
    val maxEntryCount: Int = DEFAULT_MAX_ENTRY_COUNT,
    val maxSingleEntryBytes: Long = DEFAULT_MAX_SINGLE_ENTRY_BYTES,
    val maxTotalUncompressedBytes: Long = DEFAULT_MAX_TOTAL_UNCOMPRESSED_BYTES,
) {
    companion object {
        const val DEFAULT_MAX_ENTRY_COUNT = 256
        const val DEFAULT_MAX_SINGLE_ENTRY_BYTES = 2L * 1024L * 1024L * 1024L // 2 GiB
        const val DEFAULT_MAX_TOTAL_UNCOMPRESSED_BYTES = 4L * 1024L * 1024L * 1024L // 4 GiB
    }
}

data class RawArchiveEntry(
    val name: String,
    val sizeBytes: Long,
    val isDirectory: Boolean = false,
)

/**
 * Reglas puras de validación y seguridad de archivos APK/APKS.
 * Sin dependencias del framework Android para poder probarse en JVM.
 */
object ArchiveValidationPolicy {
    private val WINDOWS_DRIVE_PREFIX = Regex("^[a-zA-Z]:.*")

    fun detectFormatFromFileName(fileName: String): PackageFormat {
        val normalized = fileName.trim().lowercase(Locale.ROOT)
        return when {
            normalized.endsWith(".apk") -> PackageFormat.APK
            normalized.endsWith(".apks") -> PackageFormat.APKS
            normalized.endsWith(".xapk") -> PackageFormat.XAPK
            normalized.endsWith(".apkm") -> PackageFormat.APKM
            normalized.endsWith(".zip") -> PackageFormat.ZIP
            else -> PackageFormat.UNKNOWN
        }
    }

    /**
     * Comprueba los 4 bytes mágicos de un contenedor ZIP/APK (PK\x03\x04, PK\x05\x06 o PK\x07\x08).
     */
    fun hasZipMagicBytes(header: ByteArray): Boolean {
        if (header.size < 4) return false
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF
        if (b0 != 0x50 || b1 != 0x4B) return false
        return (b2 == 0x03 && b3 == 0x04) ||
            (b2 == 0x05 && b3 == 0x06) ||
            (b2 == 0x07 && b3 == 0x08)
    }

    /**
     * Protege contra path traversal (Zip Slip): rechaza rutas absolutas,
     * backslashes, bytes nulos, prefijos de unidad y segmentos "..".
     */
    fun isSafeEntryName(entryName: String): Boolean {
        if (entryName.isBlank()) return false
        if (entryName.indexOf('\u0000') >= 0) return false
        if (entryName.startsWith('/') || entryName.startsWith('\\')) return false
        if (entryName.contains('\\')) return false
        if (WINDOWS_DRIVE_PREFIX.matches(entryName)) return false

        val segments = entryName.split('/')
        return segments.none { it == ".." }
    }

    fun isApkEntryName(entryName: String): Boolean {
        return entryName.lowercase(Locale.ROOT).endsWith(".apk")
    }

    fun isLikelyBaseApkName(entryName: String): Boolean {
        val simpleName = entryName.substringAfterLast('/').lowercase(Locale.ROOT)
        return simpleName == "base.apk" ||
            simpleName == "base-master.apk" ||
            simpleName == "base-master_2.apk"
    }

    fun validateBundleEntries(
        entries: List<RawArchiveEntry>,
        limits: ArchiveLimits = ArchiveLimits(),
    ): PackageValidationResult {
        if (entries.isEmpty()) {
            return invalid(
                code = PackageValidationCode.CORRUPT_ARCHIVE,
                message = "El archivo .apks está vacío o no contiene entradas válidas.",
            )
        }

        if (entries.size > limits.maxEntryCount) {
            return invalid(
                code = PackageValidationCode.TOO_MANY_ENTRIES,
                message = "El paquete contiene demasiadas entradas (${entries.size}).",
                detail = "Límite máximo permitido: ${limits.maxEntryCount}.",
            )
        }

        val seenNames = mutableSetOf<String>()
        val seenNormalizedNames = mutableSetOf<String>()
        var totalBytes = 0L
        var apkCount = 0
        var hasKnownBaseName = false

        for (entry in entries) {
            if (!isSafeEntryName(entry.name)) {
                return invalid(
                    code = PackageValidationCode.PATH_TRAVERSAL,
                    message = "El paquete contiene una ruta no segura.",
                    detail = entry.name,
                )
            }

            val normalized = entry.name.trim().lowercase(Locale.ROOT)
            if (!seenNames.add(entry.name) || !seenNormalizedNames.add(normalized)) {
                return invalid(
                    code = PackageValidationCode.DUPLICATE_ENTRY,
                    message = "El paquete contiene entradas duplicadas.",
                    detail = entry.name,
                )
            }

            if (entry.isDirectory) continue

            if (entry.sizeBytes > limits.maxSingleEntryBytes) {
                return invalid(
                    code = PackageValidationCode.SIZE_LIMIT_EXCEEDED,
                    message = "Un archivo interno supera el tamaño máximo permitido.",
                    detail = entry.name,
                )
            }

            if (entry.sizeBytes > 0L) {
                if (totalBytes > Long.MAX_VALUE - entry.sizeBytes) {
                    return invalid(
                        code = PackageValidationCode.SIZE_LIMIT_EXCEEDED,
                        message = "El tamaño total del paquete supera el límite permitido.",
                    )
                }
                totalBytes += entry.sizeBytes
                if (totalBytes > limits.maxTotalUncompressedBytes) {
                    return invalid(
                        code = PackageValidationCode.SIZE_LIMIT_EXCEEDED,
                        message = "El tamaño total descomprimido supera el límite permitido.",
                    )
                }
            }

            if (isApkEntryName(entry.name)) {
                apkCount++
                if (isLikelyBaseApkName(entry.name)) {
                    hasKnownBaseName = true
                }
            }
        }

        if (apkCount == 0) {
            return invalid(
                code = PackageValidationCode.MISSING_BASE_APK,
                message = "El paquete .apks no contiene ningún archivo .apk.",
            )
        }

        if (!hasKnownBaseName) {
            return invalid(
                code = PackageValidationCode.MISSING_BASE_APK,
                message = "El paquete .apks no contiene un base.apk identificable.",
                detail = "Se esperaba base.apk o splits/base-master.apk.",
            )
        }

        return PackageValidationResult.Valid
    }

    /**
     * Valida consistencia de packageName, versionCode y firma SHA-256 entre el APK base y sus splits.
     */
    fun validateApkConsistency(entries: List<PackageEntryInfo>): PackageValidationResult {
        if (entries.isEmpty()) {
            return invalid(
                code = PackageValidationCode.MISSING_BASE_APK,
                message = "No se encontraron archivos APK para validar.",
            )
        }

        val base = entries.firstOrNull { it.isBaseApk }
            ?: return invalid(
                code = PackageValidationCode.MISSING_BASE_APK,
                message = "No se encontró el APK base dentro del paquete.",
            )

        val basePkg = base.packageName
        if (basePkg.isNullOrBlank()) {
            return invalid(
                code = PackageValidationCode.INVALID_APK_METADATA,
                message = "No se pudo leer el nombre de paquete del APK base.",
                detail = base.entryName,
            )
        }

        val baseVersion = base.versionCode
        if (baseVersion == null || baseVersion < 0L) {
            return invalid(
                code = PackageValidationCode.INVALID_APK_METADATA,
                message = "No se pudo leer la versión del APK base.",
                detail = base.entryName,
            )
        }

        val baseSigs = base.signingSha256
        for (entry in entries) {
            if (entry === base) continue

            val entryPkg = entry.packageName
            if (entryPkg.isNullOrBlank()) {
                return invalid(
                    code = PackageValidationCode.INVALID_APK_METADATA,
                    message = "No se pudo leer la información de un split.",
                    detail = entry.entryName,
                )
            }

            if (entryPkg != basePkg) {
                return invalid(
                    code = PackageValidationCode.PACKAGE_NAME_MISMATCH,
                    message = "Un split pertenece a otro paquete distinto al base.",
                    detail = "${entry.entryName}: $entryPkg != $basePkg",
                )
            }

            val entryVersion = entry.versionCode
            if (entryVersion == null || entryVersion != baseVersion) {
                return invalid(
                    code = PackageValidationCode.VERSION_CODE_MISMATCH,
                    message = "La versión de un split no coincide con el APK base.",
                    detail = "${entry.entryName}: $entryVersion != $baseVersion",
                )
            }

            if (baseSigs.isNotEmpty() && entry.signingSha256.isNotEmpty() && entry.signingSha256 != baseSigs) {
                return invalid(
                    code = PackageValidationCode.SIGNATURE_MISMATCH,
                    message = "La firma de un split no coincide con la del APK base.",
                    detail = entry.entryName,
                )
            }

            if (baseSigs.isNotEmpty() && entry.signingSha256.isEmpty()) {
                return invalid(
                    code = PackageValidationCode.SIGNATURE_MISMATCH,
                    message = "No se pudo verificar la firma de un split.",
                    detail = entry.entryName,
                )
            }
        }

        return PackageValidationResult.Valid
    }

    fun unsupportedFormatResult(format: PackageFormat): PackageValidationResult.Unsupported {
        val message = when (format) {
            PackageFormat.XAPK,
            PackageFormat.APKM,
            PackageFormat.ZIP,
            -> "El formato .${format.extension} aún no es compatible en esta versión. Previsto para V0.6.0."
            else -> "Formato de archivo no compatible. Selecciona un archivo .apk o .apks."
        }
        return PackageValidationResult.Unsupported(format = format, message = message)
    }

    private fun invalid(
        code: PackageValidationCode,
        message: String,
        detail: String? = null,
    ): PackageValidationResult.Invalid {
        return PackageValidationResult.Invalid(
            PackageValidationIssue(
                code = code,
                message = message,
                detail = detail,
            ),
        )
    }
}
