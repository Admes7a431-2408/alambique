package com.example.alambique.data.installer

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

data class BinaryManifestInfo(
    val packageName: String,
    val versionCode: Long?,
    val splitName: String? = null,
)

/**
 * Lector mínimo en Kotlin puro de `AndroidManifest.xml` en formato binario AXML.
 * Se usa únicamente como respaldo cuando `PackageManager.getPackageArchiveInfo()`
 * devuelve `null` en splits puros de librerías nativas (p. ej. `split_config.arm64_v8a.apk`
 * sin `resources.arsc` ni `classes.dex`).
 */
object BinaryManifestReader {
    private const val RES_XML_TYPE = 0x0003
    private const val RES_STRING_POOL_TYPE = 0x0001
    private const val RES_XML_RESOURCE_MAP_TYPE = 0x0180
    private const val RES_XML_START_ELEMENT_TYPE = 0x0102
    private const val UTF8_FLAG = 0x0100

    private const val TYPE_STRING = 0x03
    private const val TYPE_INT_DEC = 0x10
    private const val TYPE_INT_HEX = 0x11

    private const val ATTR_RES_VERSION_CODE = 0x0101021B
    private const val ATTR_RES_VERSION_CODE_MAJOR = 0x01010576

    const val MAX_MANIFEST_BYTES = 1 * 1024 * 1024 // 1 MiB

    fun readManifestInfo(bytes: ByteArray): BinaryManifestInfo? {
        if (bytes.size < 8 || bytes.size > MAX_MANIFEST_BYTES) return null

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val fileType = buf.getShort(0).toInt() and 0xFFFF
        val fileHeaderSize = buf.getShort(2).toInt() and 0xFFFF
        val fileSize = buf.getInt(4).toLong() and 0xFFFFFFFFL

        if (fileType != RES_XML_TYPE || fileHeaderSize < 8 || fileHeaderSize > bytes.size) return null
        val limit = minOf(bytes.size.toLong(), fileSize).toInt()

        var stringPool: List<String> = emptyList()
        var resourceMap: IntArray = IntArray(0)
        var offset = fileHeaderSize

        while (offset + 8 <= limit) {
            val chunkType = buf.getShort(offset).toInt() and 0xFFFF
            val chunkHeaderSize = buf.getShort(offset + 2).toInt() and 0xFFFF
            val chunkSizeLong = buf.getInt(offset + 4).toLong() and 0xFFFFFFFFL
            if (chunkHeaderSize < 8 || chunkSizeLong < chunkHeaderSize || offset + chunkSizeLong > limit) {
                return null
            }
            val chunkEnd = (offset + chunkSizeLong).toInt()

            when (chunkType) {
                RES_STRING_POOL_TYPE -> {
                    stringPool = parseStringPool(buf, offset, chunkEnd) ?: return null
                }

                RES_XML_RESOURCE_MAP_TYPE -> {
                    val mapStart = offset + chunkHeaderSize
                    val count = (chunkEnd - mapStart) / 4
                    if (count > 0) {
                        resourceMap = IntArray(count) { i -> buf.getInt(mapStart + i * 4) }
                    }
                }

                RES_XML_START_ELEMENT_TYPE -> {
                    val attrExtStart = offset + chunkHeaderSize
                    if (attrExtStart + 20 > chunkEnd) return null
                    val elementNameIdx = buf.getInt(attrExtStart + 4)
                    val elementName = stringPool.getOrNull(elementNameIdx) ?: return null
                    if (elementName == "manifest") {
                        return parseManifestElement(
                            buf = buf,
                            attrExtStart = attrExtStart,
                            chunkEnd = chunkEnd,
                            stringPool = stringPool,
                            resourceMap = resourceMap,
                        )
                    }
                }
            }

            offset = chunkEnd
        }

        return null
    }

    private fun parseManifestElement(
        buf: ByteBuffer,
        attrExtStart: Int,
        chunkEnd: Int,
        stringPool: List<String>,
        resourceMap: IntArray,
    ): BinaryManifestInfo? {
        val attributeStart = buf.getShort(attrExtStart + 8).toInt() and 0xFFFF
        val attributeSize = buf.getShort(attrExtStart + 10).toInt() and 0xFFFF
        val attributeCount = buf.getShort(attrExtStart + 12).toInt() and 0xFFFF

        if (attributeSize < 20) return null

        var packageName: String? = null
        var versionCodeMinor: Int? = null
        var versionCodeMajor: Int? = null
        var splitName: String? = null

        val firstAttrOffset = attrExtStart + attributeStart
        for (i in 0 until attributeCount) {
            val attrOffset = firstAttrOffset + i * attributeSize
            if (attrOffset + 20 > chunkEnd) break

            val nameIdx = buf.getInt(attrOffset + 4)
            val rawValueIdx = buf.getInt(attrOffset + 8)
            val dataType = buf.get(attrOffset + 15).toInt() and 0xFF
            val data = buf.getInt(attrOffset + 16)

            val attrName = stringPool.getOrNull(nameIdx)
            val resId = resourceMap.getOrNull(nameIdx) ?: 0

            val stringValue: String? = when {
                dataType == TYPE_STRING -> stringPool.getOrNull(data)
                rawValueIdx >= 0 -> stringPool.getOrNull(rawValueIdx)
                else -> null
            }

            when {
                attrName == "package" -> {
                    packageName = stringValue?.takeIf { it.isNotBlank() }
                }

                attrName == "split" -> {
                    splitName = stringValue?.takeIf { it.isNotBlank() }
                }

                resId == ATTR_RES_VERSION_CODE || attrName == "versionCode" -> {
                    if (dataType == TYPE_INT_DEC || dataType == TYPE_INT_HEX) {
                        versionCodeMinor = data
                    } else {
                        versionCodeMinor = stringValue?.toIntOrNull()
                    }
                }

                resId == ATTR_RES_VERSION_CODE_MAJOR || attrName == "versionCodeMajor" -> {
                    if (dataType == TYPE_INT_DEC || dataType == TYPE_INT_HEX) {
                        versionCodeMajor = data
                    } else {
                        versionCodeMajor = stringValue?.toIntOrNull()
                    }
                }
            }
        }

        val resolvedPackage = packageName ?: return null
        val versionCode: Long? = versionCodeMinor?.let { minor ->
            val major = versionCodeMajor ?: 0
            (major.toLong() shl 32) or (minor.toLong() and 0xFFFFFFFFL)
        }

        return BinaryManifestInfo(
            packageName = resolvedPackage,
            versionCode = versionCode,
            splitName = splitName,
        )
    }

    private fun parseStringPool(buf: ByteBuffer, chunkStart: Int, chunkEnd: Int): List<String>? {
        if (chunkStart + 28 > chunkEnd) return null
        val stringCount = buf.getInt(chunkStart + 8)
        val flags = buf.getInt(chunkStart + 16)
        val stringsStart = buf.getInt(chunkStart + 20)
        if (stringCount < 0 || stringsStart < 0) return null

        val offsetsStart = chunkStart + 28
        if (offsetsStart.toLong() + stringCount.toLong() * 4L > chunkEnd.toLong()) return null

        val poolDataStart = chunkStart + stringsStart
        if (poolDataStart < chunkStart || poolDataStart > chunkEnd) return null

        val isUtf8 = (flags and UTF8_FLAG) != 0
        val result = ArrayList<String>(stringCount)

        for (i in 0 until stringCount) {
            val relOffset = buf.getInt(offsetsStart + i * 4)
            if (relOffset < 0) return null
            val pos = poolDataStart + relOffset
            if (pos < poolDataStart || pos >= chunkEnd) return null

            val decoded = if (isUtf8) {
                readUtf8String(buf, pos, chunkEnd)
            } else {
                readUtf16String(buf, pos, chunkEnd)
            } ?: return null

            result.add(decoded)
        }

        return result
    }

    private fun readUtf8String(buf: ByteBuffer, start: Int, chunkEnd: Int): String? {
        var pos = start
        // Longitud en UTF-16 (1 o 2 bytes) - la saltamos
        if (pos >= chunkEnd) return null
        val utf16LenFirst = buf.get(pos).toInt() and 0xFF
        pos += if ((utf16LenFirst and 0x80) != 0) 2 else 1

        // Longitud en bytes UTF-8 (1 o 2 bytes)
        if (pos >= chunkEnd) return null
        val byteLenFirst = buf.get(pos).toInt() and 0xFF
        val byteLen: Int
        if ((byteLenFirst and 0x80) != 0) {
            if (pos + 1 >= chunkEnd) return null
            val byteLenSecond = buf.get(pos + 1).toInt() and 0xFF
            byteLen = ((byteLenFirst and 0x7F) shl 8) or byteLenSecond
            pos += 2
        } else {
            byteLen = byteLenFirst
            pos += 1
        }

        if (byteLen < 0 || pos + byteLen > chunkEnd) return null
        val strBytes = ByteArray(byteLen)
        for (i in 0 until byteLen) {
            strBytes[i] = buf.get(pos + i)
        }
        return String(strBytes, StandardCharsets.UTF_8)
    }

    private fun readUtf16String(buf: ByteBuffer, start: Int, chunkEnd: Int): String? {
        var pos = start
        if (pos + 2 > chunkEnd) return null
        val first = buf.getShort(pos).toInt() and 0xFFFF
        val charLen: Int
        if ((first and 0x8000) != 0) {
            if (pos + 4 > chunkEnd) return null
            val second = buf.getShort(pos + 2).toInt() and 0xFFFF
            charLen = ((first and 0x7FFF) shl 16) or second
            pos += 4
        } else {
            charLen = first
            pos += 2
        }

        val byteLenLong = charLen.toLong() * 2L
        if (byteLenLong < 0L || pos.toLong() + byteLenLong > chunkEnd.toLong()) return null
        val byteLen = byteLenLong.toInt()
        val strBytes = ByteArray(byteLen)
        for (i in 0 until byteLen) {
            strBytes[i] = buf.get(pos + i)
        }
        return String(strBytes, StandardCharsets.UTF_16LE)
    }
}
