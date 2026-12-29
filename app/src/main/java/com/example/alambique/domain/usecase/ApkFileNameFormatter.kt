package com.example.alambique.domain.usecase

import com.example.alambique.domain.model.InstalledApp

/**
 * Genera el nombre del APK extraído con el formato:
 * nombre_packageName_versionName_Vcódigo.apk
 *
 * Sanitiza caracteres inválidos para nombres de archivo y omite versionName si falta o es "null".
 */
object ApkFileNameFormatter {
    private const val EXTENSION = ".apk"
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

        return "$baseName$EXTENSION"
    }

    private fun sanitizeSegment(raw: String): String {
        return raw
            .trim()
            .replace(INVALID_CHARS_REGEX, "_")
            .replace(MULTIPLE_UNDERSCORES_REGEX, "_")
            .trim('.', '_', '-')
    }
}
