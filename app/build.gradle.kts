plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val persistentDebugKeystore = System.getenv("LOYALTY_DEBUG_KEYSTORE")?.takeIf { it.isNotBlank() }

android {
    namespace = "com.muzsielod.loyaltycards"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.muzsielod.loyaltycards"
        minSdk = 24
        targetSdk = 36
        versionCode = 10
        versionName = "0.3.7"
        ndk {
            // The app is for Android phones; omit emulator-only x86 binaries from the APK.
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    if (persistentDebugKeystore != null) {
        signingConfigs {
            create("persistentDebug") {
                storeFile = file(persistentDebugKeystore)
                storePassword = System.getenv("LOYALTY_DEBUG_KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("LOYALTY_DEBUG_KEY_ALIAS") ?: "loyalty-debug"
                keyPassword = System.getenv("LOYALTY_DEBUG_KEY_PASSWORD") ?: ""
            }
        }
    }


    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        getByName("debug") {
            if (persistentDebugKeystore != null) {
                signingConfig = signingConfigs.getByName("persistentDebug")
            }
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)

    implementation("androidx.core:core:1.19.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.camera:camera-camera2:1.7.0")
    implementation("androidx.camera:camera-lifecycle:1.7.0")
    implementation("androidx.camera:camera-view:1.7.0")

    // Bundled barcode model: recognition stays on-device.
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    implementation("com.google.zxing:core:3.5.3")

    // Local retailer SVG logos; no logo network requests or external service.
    implementation("com.caverock:androidsvg-aar:1.4")
}
