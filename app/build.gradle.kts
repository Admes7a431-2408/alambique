import java.util.Properties
import org.gradle.api.GradleException

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.isFile) {
        keystorePropertiesFile.inputStream().use(::load)
    }
}

fun signingValue(propertyKey: String, envKey: String): String? {
    return keystoreProperties.getProperty(propertyKey)?.takeIf { it.isNotBlank() }
        ?: System.getenv(envKey)?.takeIf { it.isNotBlank() }
}

val releaseStoreFilePath = signingValue("storeFile", "ALAMBIQUE_STORE_FILE")
val releaseStorePassword = signingValue("storePassword", "ALAMBIQUE_STORE_PASSWORD")
val releaseKeyAlias = signingValue("keyAlias", "ALAMBIQUE_KEY_ALIAS")
val releaseKeyPassword = signingValue("keyPassword", "ALAMBIQUE_KEY_PASSWORD")
val hasAnyReleaseSigningValue = listOf(
    releaseStoreFilePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).any { !it.isNullOrBlank() }
val hasCompleteReleaseSigningValues = !releaseStoreFilePath.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()
val releaseStoreFileExists = !releaseStoreFilePath.isNullOrBlank() &&
    file(releaseStoreFilePath).isFile

if (hasAnyReleaseSigningValue && !hasCompleteReleaseSigningValues) {
    throw GradleException("Release signing configuration is incomplete; provide all four keystore values.")
}
if (hasCompleteReleaseSigningValues && !releaseStoreFileExists) {
    throw GradleException("Release keystore file does not exist at the configured storeFile path.")
}
val hasReleaseSigning = hasCompleteReleaseSigningValues && releaseStoreFileExists

android {
    // namespace se mantiene en com.example.alambique para evitar refactors innecesarios;
    // la identidad permanente de la app es applicationId = "com.alambique".
    namespace = "com.example.alambique"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.alambique"
        minSdk = 26
        targetSdk = 33
        versionCode = 9
        versionName = "0.5.2"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFilePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Solo firma con clave release real cuando existe configuración válida;
            // nunca reutiliza la clave debug para un artefacto release.
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
}
