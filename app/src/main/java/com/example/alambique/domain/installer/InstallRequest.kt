package com.example.alambique.domain.installer

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class InstallRequest(
    val sourceUri: Uri,
    val expectedPackageName: String? = null,
    val expectedVersionCode: Long? = null,
    val metadata: PackageMetadata? = null,
)
