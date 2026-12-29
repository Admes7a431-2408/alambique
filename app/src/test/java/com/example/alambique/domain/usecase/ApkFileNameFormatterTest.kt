package com.example.alambique.domain.usecase

import com.example.alambique.domain.model.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Test

class ApkFileNameFormatterTest {

    @Test
    fun format_standaloneAppProducesApkExtension() {
        val app = InstalledApp(
            name = "Alambique",
            packageName = "com.example.alambique",
            versionName = "0.5.0",
            versionCode = 7L,
            sourceDir = "/data/app/base.apk",
            isSystemApp = false,
        )
        assertEquals("Alambique_com.example.alambique_0.5.0_V7.apk", ApkFileNameFormatter.format(app))
    }

    @Test
    fun format_splitAppProducesApksExtensionAndSanitizesCharacters() {
        val app = InstalledApp(
            name = "Mi App: Pro / Test",
            packageName = "com.example.pro",
            versionName = "2.1.0",
            versionCode = 120L,
            sourceDir = "/data/app/base.apk",
            splitSourceDirs = listOf(
                "/data/app/split_config.arm64_v8a.apk",
                "/data/app/split_config.es.apk",
            ),
            isSystemApp = false,
        )
        assertEquals("Mi_App_Pro_Test_com.example.pro_2.1.0_V120.apks", ApkFileNameFormatter.format(app))
    }

    @Test
    fun format_omitsNullVersionName() {
        val app = InstalledApp(
            name = "Demo",
            packageName = "com.example.demo",
            versionName = "null",
            versionCode = 1L,
            sourceDir = "/system/app/demo.apk",
            isSystemApp = true,
        )
        assertEquals("Demo_com.example.demo_V1.apk", ApkFileNameFormatter.format(app))
    }
}
