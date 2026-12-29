package com.example.alambique.data.installer

import com.example.alambique.domain.installer.PackageEntryInfo
import com.example.alambique.domain.installer.PackageFormat
import com.example.alambique.domain.installer.PackageValidationCode
import com.example.alambique.domain.installer.PackageValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveValidationPolicyTest {

    @Test
    fun detectFormatFromFileName_recognizesSupportedAndDeferredFormats() {
        assertEquals(PackageFormat.APK, ArchiveValidationPolicy.detectFormatFromFileName("app.apk"))
        assertEquals(PackageFormat.APK, ArchiveValidationPolicy.detectFormatFromFileName("  MY_APP.APK  "))
        assertEquals(PackageFormat.APKS, ArchiveValidationPolicy.detectFormatFromFileName("bundle.apks"))
        assertEquals(PackageFormat.XAPK, ArchiveValidationPolicy.detectFormatFromFileName("game.xapk"))
        assertEquals(PackageFormat.APKM, ArchiveValidationPolicy.detectFormatFromFileName("mirror.apkm"))
        assertEquals(PackageFormat.ZIP, ArchiveValidationPolicy.detectFormatFromFileName("archive.zip"))
        assertEquals(PackageFormat.UNKNOWN, ArchiveValidationPolicy.detectFormatFromFileName("readme.txt"))
        assertEquals(PackageFormat.UNKNOWN, ArchiveValidationPolicy.detectFormatFromFileName("noextension"))
    }

    @Test
    fun unsupportedFormatResult_mentionsV060ForDeferredFormats() {
        for (format in listOf(PackageFormat.XAPK, PackageFormat.APKM, PackageFormat.ZIP)) {
            val result = ArchiveValidationPolicy.unsupportedFormatResult(format)
            assertEquals(format, result.format)
            assertFalse(result.isValid)
            assertTrue(result.message.contains("V0.6.0"))
        }

        val unknown = ArchiveValidationPolicy.unsupportedFormatResult(PackageFormat.UNKNOWN)
        assertEquals(PackageFormat.UNKNOWN, unknown.format)
        assertFalse(unknown.isValid)
        assertTrue(unknown.message.contains(".apk"))
    }

    @Test
    fun hasZipMagicBytes_validatesKnownHeadersAndRejectsCorruptOrShortData() {
        assertTrue(ArchiveValidationPolicy.hasZipMagicBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04)))
        assertTrue(ArchiveValidationPolicy.hasZipMagicBytes(byteArrayOf(0x50, 0x4B, 0x05, 0x06, 0x00)))
        assertTrue(ArchiveValidationPolicy.hasZipMagicBytes(byteArrayOf(0x50, 0x4B, 0x07, 0x08)))

        assertFalse(ArchiveValidationPolicy.hasZipMagicBytes(byteArrayOf()))
        assertFalse(ArchiveValidationPolicy.hasZipMagicBytes(byteArrayOf(0x50, 0x4B, 0x03)))
        assertFalse(ArchiveValidationPolicy.hasZipMagicBytes(byteArrayOf(0x00, 0x00, 0x00, 0x00)))
        assertFalse(ArchiveValidationPolicy.hasZipMagicBytes(byteArrayOf(0x50, 0x4B, 0x01, 0x02)))
    }

    @Test
    fun isSafeEntryName_blocksTraversalAbsoluteBackslashNullAndDrivePrefix() {
        assertTrue(ArchiveValidationPolicy.isSafeEntryName("base.apk"))
        assertTrue(ArchiveValidationPolicy.isSafeEntryName("splits/base-master.apk"))
        assertTrue(ArchiveValidationPolicy.isSafeEntryName("split_config.arm64_v8a.apk"))

        assertFalse(ArchiveValidationPolicy.isSafeEntryName(""))
        assertFalse(ArchiveValidationPolicy.isSafeEntryName("   "))
        assertFalse(ArchiveValidationPolicy.isSafeEntryName("../base.apk"))
        assertFalse(ArchiveValidationPolicy.isSafeEntryName("splits/../../evil.apk"))
        assertFalse(ArchiveValidationPolicy.isSafeEntryName("/etc/passwd"))
        assertFalse(ArchiveValidationPolicy.isSafeEntryName("\\windows\\evil.apk"))
        assertFalse(ArchiveValidationPolicy.isSafeEntryName("splits\\base.apk"))
        assertFalse(ArchiveValidationPolicy.isSafeEntryName("C:\\temp\\base.apk"))
        assertFalse(ArchiveValidationPolicy.isSafeEntryName("base.apk\u0000.txt"))
    }

    @Test
    fun isLikelyBaseApkName_matchesStandardBaseNames() {
        assertTrue(ArchiveValidationPolicy.isLikelyBaseApkName("base.apk"))
        assertTrue(ArchiveValidationPolicy.isLikelyBaseApkName("BASE.APK"))
        assertTrue(ArchiveValidationPolicy.isLikelyBaseApkName("splits/base-master.apk"))
        assertTrue(ArchiveValidationPolicy.isLikelyBaseApkName("splits/base-master_2.apk"))

        assertFalse(ArchiveValidationPolicy.isLikelyBaseApkName("split_config.es.apk"))
        assertFalse(ArchiveValidationPolicy.isLikelyBaseApkName("app.apk"))
    }

    @Test
    fun validateBundleEntries_acceptsValidApksBundle() {
        val entries = listOf(
            RawArchiveEntry("base.apk", sizeBytes = 10_000L),
            RawArchiveEntry("split_config.arm64_v8a.apk", sizeBytes = 4_000L),
            RawArchiveEntry("split_config.es.apk", sizeBytes = 1_500L),
            RawArchiveEntry("toc.pb", sizeBytes = 200L),
        )
        assertEquals(PackageValidationResult.Valid, ArchiveValidationPolicy.validateBundleEntries(entries))
    }

    @Test
    fun validateBundleEntries_acceptsBundletoolSplitsBaseMaster() {
        val entries = listOf(
            RawArchiveEntry("splits/", sizeBytes = 0L, isDirectory = true),
            RawArchiveEntry("splits/base-master.apk", sizeBytes = 8_000L),
            RawArchiveEntry("splits/base-arm64_v8a.apk", sizeBytes = 3_000L),
        )
        assertEquals(PackageValidationResult.Valid, ArchiveValidationPolicy.validateBundleEntries(entries))
    }

    @Test
    fun validateBundleEntries_rejectsEmptyArchiveAsCorrupt() {
        val result = ArchiveValidationPolicy.validateBundleEntries(emptyList())
        assertInvalidCode(PackageValidationCode.CORRUPT_ARCHIVE, result)
    }

    @Test
    fun validateBundleEntries_rejectsArchiveWithoutAnyApkOrWithoutBaseApk() {
        val noApk = listOf(RawArchiveEntry("toc.pb", sizeBytes = 100L))
        assertInvalidCode(PackageValidationCode.MISSING_BASE_APK, ArchiveValidationPolicy.validateBundleEntries(noApk))

        val onlySplits = listOf(
            RawArchiveEntry("split_config.es.apk", sizeBytes = 1_000L),
            RawArchiveEntry("split_config.arm64_v8a.apk", sizeBytes = 2_000L),
        )
        assertInvalidCode(PackageValidationCode.MISSING_BASE_APK, ArchiveValidationPolicy.validateBundleEntries(onlySplits))
    }

    @Test
    fun validateBundleEntries_rejectsDuplicateEntriesExactAndCaseInsensitive() {
        val exact = listOf(
            RawArchiveEntry("base.apk", sizeBytes = 1_000L),
            RawArchiveEntry("base.apk", sizeBytes = 1_000L),
        )
        assertInvalidCode(PackageValidationCode.DUPLICATE_ENTRY, ArchiveValidationPolicy.validateBundleEntries(exact))

        val caseInsensitive = listOf(
            RawArchiveEntry("base.apk", sizeBytes = 1_000L),
            RawArchiveEntry("BASE.APK", sizeBytes = 1_000L),
        )
        assertInvalidCode(PackageValidationCode.DUPLICATE_ENTRY, ArchiveValidationPolicy.validateBundleEntries(caseInsensitive))
    }

    @Test
    fun validateBundleEntries_rejectsTraversalAndAbsolutePaths() {
        val parentTraversal = listOf(
            RawArchiveEntry("../base.apk", sizeBytes = 1_000L),
        )
        assertInvalidCode(PackageValidationCode.PATH_TRAVERSAL, ArchiveValidationPolicy.validateBundleEntries(parentTraversal))

        val nestedTraversal = listOf(
            RawArchiveEntry("base.apk", sizeBytes = 1_000L),
            RawArchiveEntry("splits/../../evil.apk", sizeBytes = 500L),
        )
        assertInvalidCode(PackageValidationCode.PATH_TRAVERSAL, ArchiveValidationPolicy.validateBundleEntries(nestedTraversal))

        val absolutePath = listOf(
            RawArchiveEntry("/base.apk", sizeBytes = 1_000L),
        )
        assertInvalidCode(PackageValidationCode.PATH_TRAVERSAL, ArchiveValidationPolicy.validateBundleEntries(absolutePath))
    }

    @Test
    fun validateBundleEntries_rejectsTooManyEntries() {
        val limits = ArchiveLimits(maxEntryCount = 3)
        val entries = listOf(
            RawArchiveEntry("base.apk", sizeBytes = 100L),
            RawArchiveEntry("s1.apk", sizeBytes = 100L),
            RawArchiveEntry("s2.apk", sizeBytes = 100L),
            RawArchiveEntry("s3.apk", sizeBytes = 100L),
        )
        assertInvalidCode(PackageValidationCode.TOO_MANY_ENTRIES, ArchiveValidationPolicy.validateBundleEntries(entries, limits))
    }

    @Test
    fun validateBundleEntries_rejectsOversizedSingleEntryAndTotalSize() {
        val singleLimits = ArchiveLimits(maxSingleEntryBytes = 1_000L, maxTotalUncompressedBytes = 5_000L)
        val singleTooBig = listOf(RawArchiveEntry("base.apk", sizeBytes = 1_001L))
        assertInvalidCode(
            PackageValidationCode.SIZE_LIMIT_EXCEEDED,
            ArchiveValidationPolicy.validateBundleEntries(singleTooBig, singleLimits),
        )

        val totalLimits = ArchiveLimits(maxSingleEntryBytes = 1_000L, maxTotalUncompressedBytes = 1_500L)
        val totalTooBig = listOf(
            RawArchiveEntry("base.apk", sizeBytes = 900L),
            RawArchiveEntry("split_config.es.apk", sizeBytes = 700L),
        )
        assertInvalidCode(
            PackageValidationCode.SIZE_LIMIT_EXCEEDED,
            ArchiveValidationPolicy.validateBundleEntries(totalTooBig, totalLimits),
        )

        val overflowEntries = listOf(
            RawArchiveEntry("base.apk", sizeBytes = Long.MAX_VALUE),
            RawArchiveEntry("split_config.es.apk", sizeBytes = 10L),
        )
        assertInvalidCode(
            PackageValidationCode.SIZE_LIMIT_EXCEEDED,
            ArchiveValidationPolicy.validateBundleEntries(
                overflowEntries,
                ArchiveLimits(maxSingleEntryBytes = Long.MAX_VALUE, maxTotalUncompressedBytes = Long.MAX_VALUE),
            ),
        )
    }

    @Test
    fun validateApkConsistency_acceptsValidStandaloneAndMatchingSplitBundle() {
        val sig = setOf("abc123")
        val standalone = listOf(
            PackageEntryInfo("base.apk", 10_000L, isBaseApk = true, "com.example.app", 42L, sig),
        )
        assertEquals(PackageValidationResult.Valid, ArchiveValidationPolicy.validateApkConsistency(standalone))

        val splitBundle = listOf(
            PackageEntryInfo("base.apk", 10_000L, isBaseApk = true, "com.example.app", 42L, sig),
            PackageEntryInfo("split_config.es.apk", 1_500L, isBaseApk = false, "com.example.app", 42L, sig),
            PackageEntryInfo("split_config.arm64_v8a.apk", 4_000L, isBaseApk = false, "com.example.app", 42L, sig),
        )
        assertEquals(PackageValidationResult.Valid, ArchiveValidationPolicy.validateApkConsistency(splitBundle))
    }

    @Test
    fun validateApkConsistency_rejectsMissingBaseAndInvalidMetadata() {
        assertInvalidCode(
            PackageValidationCode.MISSING_BASE_APK,
            ArchiveValidationPolicy.validateApkConsistency(emptyList()),
        )

        val noBaseFlag = listOf(
            PackageEntryInfo("split_config.es.apk", 1_500L, isBaseApk = false, "com.example.app", 42L, setOf("abc")),
        )
        assertInvalidCode(
            PackageValidationCode.MISSING_BASE_APK,
            ArchiveValidationPolicy.validateApkConsistency(noBaseFlag),
        )

        val blankBasePkg = listOf(
            PackageEntryInfo("base.apk", 10_000L, isBaseApk = true, packageName = "", versionCode = 42L),
        )
        assertInvalidCode(
            PackageValidationCode.INVALID_APK_METADATA,
            ArchiveValidationPolicy.validateApkConsistency(blankBasePkg),
        )

        val negativeBaseVersion = listOf(
            PackageEntryInfo("base.apk", 10_000L, isBaseApk = true, packageName = "com.example.app", versionCode = -1L),
        )
        assertInvalidCode(
            PackageValidationCode.INVALID_APK_METADATA,
            ArchiveValidationPolicy.validateApkConsistency(negativeBaseVersion),
        )
    }

    @Test
    fun validateApkConsistency_rejectsMismatchedPackageNameVersionCodeAndSignature() {
        val sigA = setOf("aaa111")
        val sigB = setOf("bbb222")

        val pkgMismatch = listOf(
            PackageEntryInfo("base.apk", 10_000L, true, "com.example.app", 10L, sigA),
            PackageEntryInfo("split_config.es.apk", 1_000L, false, "com.other.app", 10L, sigA),
        )
        assertInvalidCode(
            PackageValidationCode.PACKAGE_NAME_MISMATCH,
            ArchiveValidationPolicy.validateApkConsistency(pkgMismatch),
        )

        val versionMismatch = listOf(
            PackageEntryInfo("base.apk", 10_000L, true, "com.example.app", 10L, sigA),
            PackageEntryInfo("split_config.es.apk", 1_000L, false, "com.example.app", 11L, sigA),
        )
        assertInvalidCode(
            PackageValidationCode.VERSION_CODE_MISMATCH,
            ArchiveValidationPolicy.validateApkConsistency(versionMismatch),
        )

        val sigMismatch = listOf(
            PackageEntryInfo("base.apk", 10_000L, true, "com.example.app", 10L, sigA),
            PackageEntryInfo("split_config.es.apk", 1_000L, false, "com.example.app", 10L, sigB),
        )
        assertInvalidCode(
            PackageValidationCode.SIGNATURE_MISMATCH,
            ArchiveValidationPolicy.validateApkConsistency(sigMismatch),
        )

        // Splits puros de librerías nativas (p. ej. split_config.arm64_v8a.apk) pueden usar respaldo AXML
        // sin signingSha256; PackageInstaller.Session valida la firma criptográficamente al confirmar.
        val abiSplitFallback = listOf(
            PackageEntryInfo("base.apk", 10_000L, true, "com.example.app", 10L, sigA),
            PackageEntryInfo("split_config.arm64_v8a.apk", 50_000L, false, "com.example.app", 10L, emptySet()),
        )
        assertEquals(PackageValidationResult.Valid, ArchiveValidationPolicy.validateApkConsistency(abiSplitFallback))

        val abiSplitWrongVersion = listOf(
            PackageEntryInfo("base.apk", 10_000L, true, "com.example.app", 10L, sigA),
            PackageEntryInfo("split_config.arm64_v8a.apk", 50_000L, false, "com.example.app", 99L, emptySet()),
        )
        assertInvalidCode(
            PackageValidationCode.VERSION_CODE_MISMATCH,
            ArchiveValidationPolicy.validateApkConsistency(abiSplitWrongVersion),
        )

        val abiSplitWrongPkg = listOf(
            PackageEntryInfo("base.apk", 10_000L, true, "com.example.app", 10L, sigA),
            PackageEntryInfo("split_config.arm64_v8a.apk", 50_000L, false, "com.other.app", 10L, emptySet()),
        )
        assertInvalidCode(
            PackageValidationCode.PACKAGE_NAME_MISMATCH,
            ArchiveValidationPolicy.validateApkConsistency(abiSplitWrongPkg),
        )
    }

    private fun assertInvalidCode(expected: PackageValidationCode, actual: PackageValidationResult) {
        assertTrue("Expected Invalid($expected) but got $actual", actual is PackageValidationResult.Invalid)
        assertEquals(expected, (actual as PackageValidationResult.Invalid).issue.code)
    }
}
