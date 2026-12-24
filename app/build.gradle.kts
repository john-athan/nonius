plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace  = "dev.kaleve.nonius"
    // foundation-layout 1.13 needs API 37.1; targetSdk stays 36 on purpose.
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "dev.kaleve.nonius"
        // Android 12. Every API in here exists there, so there are no version
        // guards anywhere in the source, and it is the first release that honours
        // the data extraction rules, which keep the calibrations out of backups.
        minSdk        = 31
        targetSdk     = 36
        versionCode   = 13
        versionName   = "1.11"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled   = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // F-Droid rebuilds the APK and compares it byte for byte. The dependency
    // blob AGP adds is signed with a Google key and differs on every machine.
    dependenciesInfo {
        includeInApk    = false
        includeInBundle = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures { compose = true }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    // Used directly by sensor/ and data/, so it is declared rather than taken
    // on loan from lifecycle. This is the version the graph already resolved,
    // so declaring it changes nothing in the APK except the honesty.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Everything under core/ is plain Kotlin: no Android import, no device, no
    // Robolectric. That is where the arithmetic of every instrument lives.
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(bom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

kotlin {
    jvmToolchain(21)
}
