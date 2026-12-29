package com.example.alambique.domain.usecase

import com.example.alambique.domain.model.InstalledApp

/**
 * Genera el nombre del archivo extraído:
 * - App independiente: nombre_packageName_versionName_Vcódigo.apk
 * - App con Split APKs: nombre_packageName_versionName_Vcódigo.apks
 *
 * Sanitiza caracteres inválidos para nombres de archivo y omite versionName si falta o es "null".
 */
object ApkFileNameFormatter {
    private const val APK_EXTENSION = ".apk"
    private const val APKS_EXTENSION = ".apks"
    private val INVALID_CHARS_REGEX = Regex("[\\\\/:*?\"<>|\\s\\p{Cntrl}]+")
    private val MULTIPLE_UNDERSCORES_REGEX = Regex("_+")

    fun format(app: InstalledApp): String {
        val safeName = sanitizeSegment(app.name).ifEmpty { "app" }
        val safePackage = sanitizeSegment(app.packageName).ifEmpty { "unknown" }
        val safeVersion = app.versionName
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            ?.let(::sanitizeSegment)
            ?.takeIf { it.isNotEmpty() }
        val versionCodeSegment = "V${app.versionCode}"

        val baseName = listOfNotNull(
            safeName,
            safePackage,
            safeVersion,
            versionCodeSegment,
        ).joinToString(separator = "_")

        val extension = if (app.isSplitApk) APKS_EXTENSION else APK_EXTENSION
        return "$baseName$extension"
    }

    private fun sanitizeSegment(raw: String): String {
        return raw
            .trim()
            .replace(INVALID_CHARS_REGEX, "_")
            .replace(MULTIPLE_UNDERSCORES_REGEX, "_")
            .trim('.', '_', '-')
    }
}
