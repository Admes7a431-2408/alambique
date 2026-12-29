package com.example.alambique.domain.installer

import androidx.compose.runtime.Immutable

enum class PackageValidationCode {
    VALID,
    EMPTY_FILE,
    UNREADABLE_FILE,
    CORRUPT_ARCHIVE,
    UNSUPPORTED_FORMAT,
    MISSING_BASE_APK,
    DUPLICATE_ENTRY,
    PATH_TRAVERSAL,
    TOO_MANY_ENTRIES,
    SIZE_LIMIT_EXCEEDED,
    INVALID_APK_METADATA,
    PACKAGE_NAME_MISMATCH,
    VERSION_CODE_MISMATCH,
    SIGNATURE_MISMATCH,
    MISSING_INSTALL_PERMISSION,
    UNKNOWN_ERROR,
}

@Immutable
data class PackageValidationIssue(
    val code: PackageValidationCode,
    val message: String,
    val detail: String? = null,
)

@Immutable
sealed interface PackageValidationResult {
    data object Valid : PackageValidationResult

    data class Unsupported(
        val format: PackageFormat,
        val message: String,
    ) : PackageValidationResult

    data class Invalid(
        val issue: PackageValidationIssue,
    ) : PackageValidationResult

    val isValid: Boolean
        get() = this is Valid
}
