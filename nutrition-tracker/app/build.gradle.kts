import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing comes from environment variables so no key material lives in the repo.
// Without them, release builds use the debug key so they stay installable for testing.
val releaseKeystore: String? = System.getenv("NOURISH_KEYSTORE_FILE")
val keystorePassword: String = System.getenv("NOURISH_KEYSTORE_PASSWORD") ?: "nourish"

android {
    namespace = "io.github.booned976.nourish"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.booned976.nourish"
        minSdk = 26
        targetSdk = 35
        versionCode = System.getenv("NOURISH_VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = System.getenv("NOURISH_VERSION_NAME") ?: "1.0.0"
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = keystorePassword
                keyAlias = System.getenv("NOURISH_KEY_ALIAS") ?: "nourish"
                keyPassword = System.getenv("NOURISH_KEY_PASSWORD") ?: keystorePassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (releaseKeystore != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    testImplementation("junit:junit:4.13.2")
}
