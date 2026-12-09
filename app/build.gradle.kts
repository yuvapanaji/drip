import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// Release signing: read from keystore.properties (created by make-upload-key.ps1, never committed).
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// Beta (over-the-air) builds are made by GitHub Actions. The signing key and the version number come from
// environment variables there (see .github/workflows/beta.yml and setup-ota.ps1). Never committed.
val otaStoreFile: String? = System.getenv("OTA_STORE_FILE")
val betaVersionCode: Int = System.getenv("DRIP_VERSION_CODE")?.toIntOrNull() ?: 1
// Debug-only override so the updater can be tested against a local server: -PupdateBaseUrl=http://10.0.2.2:8000/
val updateBaseUrl: String = (project.findProperty("updateBaseUrl") as String?)
    ?: "https://github.com/yuvapanaji/drip/releases/latest/download/"

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.srini.drip"
    compileSdk = 36

    defaultConfig {
        // The Play Store identity of the app. It can never change after the first upload.
        applicationId = "com.srini.drip"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        if (otaStoreFile != null) {
            create("ota") {
                storeFile = file(otaStoreFile)
                storePassword = System.getenv("OTA_STORE_PASSWORD")
                keyAlias = System.getenv("OTA_KEY_ALIAS") ?: "ota"
                keyPassword = System.getenv("OTA_STORE_PASSWORD")
            }
        }
        if (keystoreProps.getProperty("storeFile") != null) {
            create("upload") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    flavorDimensions += "channel"
    productFlavors {
        // What goes to Google Play: fully offline, no permissions, no self-updating.
        create("play") {
            dimension = "channel"
            signingConfig = signingConfigs.findByName("upload")
            buildConfigField("String", "UPDATE_BASE_URL", "\"\"")
            // Shared results end with the store link so friends can find the game.
            buildConfigField("String", "SHARE_URL", "\"https://play.google.com/store/apps/details?id=com.srini.drip\"")
            resValue("string", "app_name", "Drip")
        }
        // "Drip Beta" for your own phones: installs next to the Play version and updates itself from
        // the latest GitHub Release. Adds INTERNET + install permissions (src/beta/AndroidManifest.xml).
        create("beta") {
            dimension = "channel"
            applicationIdSuffix = ".beta"
            versionCode = betaVersionCode
            versionNameSuffix = "-beta.$betaVersionCode"
            signingConfig = signingConfigs.findByName("ota")
            buildConfigField("String", "UPDATE_BASE_URL", "\"$updateBaseUrl\"")
            buildConfigField("String", "SHARE_URL", "\"\"")
            resValue("string", "app_name", "Drip Beta")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            resValue("string", "app_name", "Drip Dev")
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

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

ksp {
    // Room writes its database schema here so future versions can migrate saved history safely.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":engine"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material3.window.size)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
}
