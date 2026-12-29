package com.example.alambique.data.installer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

class BinaryManifestReaderTest {

    @Test
    fun readManifestInfo_parsesUtf8ManifestWithSplitAndVersionCode() {
        val strings = listOf(
            "manifest",
            "package",
            "com.airtm.android",
            "versionCode",
            "split",
            "config.arm64_v8a",
        )
        val axml = buildAxml(
            strings = strings,
            utf8 = true,
            resourceMap = intArrayOf(0, 0, 0, 0x0101021B, 0, 0),
            elementNameIdx = 0,
            attributes = listOf(
                AxmlAttr(nameIdx = 1, rawValueIdx = 2, dataType = 0x03, data = 2),
                AxmlAttr(nameIdx = 3, rawValueIdx = -1, dataType = 0x10, data = 559),
                AxmlAttr(nameIdx = 4, rawValueIdx = 5, dataType = 0x03, data = 5),
            ),
        )

        val info = BinaryManifestReader.readManifestInfo(axml)
        assertEquals(
            BinaryManifestInfo(
                packageName = "com.airtm.android",
                versionCode = 559L,
                splitName = "config.arm64_v8a",
            ),
            info,
        )
    }

    @Test
    fun readManifestInfo_parsesUtf16ManifestWithVersionCodeMajor() {
        val strings = listOf(
            "manifest",
            "package",
            "com.bitchat.droid",
            "versionCode",
            "versionCodeMajor",
        )
        val axml = buildAxml(
            strings = strings,
            utf8 = false,
            resourceMap = intArrayOf(0, 0, 0, 0x0101021B, 0x01010576),
            elementNameIdx = 0,
            attributes = listOf(
                AxmlAttr(nameIdx = 1, rawValueIdx = 2, dataType = 0x03, data = 2),
                AxmlAttr(nameIdx = 3, rawValueIdx = -1, dataType = 0x10, data = 42),
                AxmlAttr(nameIdx = 4, rawValueIdx = -1, dataType = 0x10, data = 2),
            ),
        )

        val info = BinaryManifestReader.readManifestInfo(axml)
        val expectedVersion = (2L shl 32) or 42L
        assertEquals(
            BinaryManifestInfo(
                packageName = "com.bitchat.droid",
                versionCode = expectedVersion,
                splitName = null,
            ),
            info,
        )
    }

    @Test
    fun readManifestInfo_returnsNullForMissingPackageOrCorruptBytes() {
        assertNull(BinaryManifestReader.readManifestInfo(byteArrayOf()))
        assertNull(BinaryManifestReader.readManifestInfo(byteArrayOf(0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07)))

        val missingPkg = buildAxml(
            strings = listOf("manifest", "versionCode"),
            utf8 = true,
            resourceMap = intArrayOf(0, 0x0101021B),
            elementNameIdx = 0,
            attributes = listOf(
                AxmlAttr(nameIdx = 1, rawValueIdx = -1, dataType = 0x10, data = 10),
            ),
        )
        assertNull(BinaryManifestReader.readManifestInfo(missingPkg))
    }

    private data class AxmlAttr(
        val nameIdx: Int,
        val rawValueIdx: Int,
        val dataType: Int,
        val data: Int,
    )

    private fun buildAxml(
        strings: List<String>,
        utf8: Boolean,
        resourceMap: IntArray,
        elementNameIdx: Int,
        attributes: List<AxmlAttr>,
    ): ByteArray {
        val stringPoolChunk = buildStringPoolChunk(strings, utf8)
        val resMapChunk = buildResourceMapChunk(resourceMap)
        val startElemChunk = buildStartElementChunk(elementNameIdx, attributes)

        val totalSize = 8 + stringPoolChunk.size + resMapChunk.size + startElemChunk.size
        return ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(0x0003) // RES_XML_TYPE
            putShort(8)
            putInt(totalSize)
            put(stringPoolChunk)
            put(resMapChunk)
            put(startElemChunk)
        }.array()
    }

    private fun buildStringPoolChunk(strings: List<String>, utf8: Boolean): ByteArray {
        val dataOut = ByteArrayOutputStream()
        val offsets = IntArray(strings.size)
        for ((index, str) in strings.withIndex()) {
            offsets[index] = dataOut.size()
            if (utf8) {
                val utf8Bytes = str.toByteArray(StandardCharsets.UTF_8)
                dataOut.write(str.length)
                dataOut.write(utf8Bytes.size)
                dataOut.write(utf8Bytes)
                dataOut.write(0)
            } else {
                val utf16Bytes = str.toByteArray(StandardCharsets.UTF_16LE)
                dataOut.write(str.length and 0xFF)
                dataOut.write((str.length ushr 8) and 0xFF)
                dataOut.write(utf16Bytes)
                dataOut.write(0)
                dataOut.write(0)
            }
        }
        val rawData = dataOut.toByteArray()
        val paddedLen = (rawData.size + 3) and 3.inv()
        val stringsStart = 28 + strings.size * 4
        val chunkSize = stringsStart + paddedLen
        return ByteBuffer.allocate(chunkSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(0x0001) // RES_STRING_POOL_TYPE
            putShort(28)
            putInt(chunkSize)
            putInt(strings.size)
            putInt(0) // styleCount
            putInt(if (utf8) 0x0100 else 0)
            putInt(stringsStart)
            putInt(0) // stylesStart
            for (offset in offsets) putInt(offset)
            put(rawData)
        }.array()
    }

    private fun buildResourceMapChunk(resourceMap: IntArray): ByteArray {
        val chunkSize = 8 + resourceMap.size * 4
        return ByteBuffer.allocate(chunkSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(0x0180) // RES_XML_RESOURCE_MAP_TYPE
            putShort(8)
            putInt(chunkSize)
            for (id in resourceMap) putInt(id)
        }.array()
    }

    private fun buildStartElementChunk(elementNameIdx: Int, attributes: List<AxmlAttr>): ByteArray {
        val attrSize = 20
        val chunkSize = 16 + 20 + attributes.size * attrSize
        return ByteBuffer.allocate(chunkSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(0x0102) // RES_XML_START_ELEMENT_TYPE
            putShort(16)
            putInt(chunkSize)
            putInt(1) // lineNumber
            putInt(-1) // comment
            putInt(-1) // namespace
            putInt(elementNameIdx)
            putShort(20) // attributeStart
            putShort(attrSize.toShort())
            putShort(attributes.size.toShort())
            putShort(0) // idIndex
            putShort(0) // classIndex
            putShort(0) // styleIndex
            for (attr in attributes) {
                putInt(-1) // namespace
                putInt(attr.nameIdx)
                putInt(attr.rawValueIdx)
                putShort(8) // TypedValue.size
                put(0) // res0
                put(attr.dataType.toByte())
                putInt(attr.data)
            }
        }.array()
    }
}
