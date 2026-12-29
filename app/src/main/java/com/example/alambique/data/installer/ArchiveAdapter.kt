package com.example.alambique.data.installer

import com.example.alambique.domain.installer.PackageFormat
import java.io.File

/**
 * Interfaz extensible para detectar formatos de paquetes (APK, APKS y futuros XAPK/APKM/ZIP)
 * y listar las entradas instalables sin modificar ni recomprimir los APKs firmados.
 */
interface ArchiveAdapter {
    val format: PackageFormat

    fun supports(fileName: String, magicHeader: ByteArray): Boolean

    fun listApkEntries(archiveFile: File, limits: ArchiveLimits): Result<List<RawArchiveEntry>>
}
