package com.example.alambique.domain.installer

enum class PackageFormat(
    val displayName: String,
    val extension: String,
    val isSupported: Boolean,
) {
    APK("APK", "apk", true),
    APKS("APKS", "apks", true),
    XAPK("XAPK", "xapk", false),
    APKM("APKM", "apkm", false),
    ZIP("ZIP", "zip", false),
    UNKNOWN("Desconocido", "", false),
}
