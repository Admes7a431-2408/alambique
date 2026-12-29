package com.example.alambique.domain.installer

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class PackageEntryInfo(
    val entryName: String,
    val sizeBytes: Long,
    val isBaseApk: Boolean,
    val packageName: String? = null,
    val versionCode: Long? = null,
    val signingSha256: Set<String> = emptySet(),
)

@Immutable
data class PackageMetadata(
    val sourceUri: Uri,
    val fileName: String,
    val format: PackageFormat,
    val appName: String,
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val totalSizeBytes: Long,
    val apkCount: Int,
    val isSplitBundle: Boolean,
    val minSdkVersion: Int? = null,
    val signingSha256: Set<String> = emptySet(),
    val entries: List<PackageEntryInfo> = emptyList(),
    val icon: ImageBitmap? = null,
    val validation: PackageValidationResult = PackageValidationResult.Valid,
)
