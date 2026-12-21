@file:Suppress("UnstableApiUsage")

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Keep all outputs under the repository root build/ directory.
layout.buildDirectory.set(rootProject.layout.buildDirectory.dir("poc-hub"))

android {
    namespace = "com.Night5449791.LSPrivilegePlus"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    defaultConfig {
        applicationId = "com.Night5449791.LSPrivilegePlus"
        minSdk = 31
        targetSdk = 37
        // Match upstream LSPrivilege 1.2 (git rev-list --count HEAD = 604).
        versionCode = 611
        versionName = "1.3.1-nova"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        localeFilters += listOf("en", "zh")
    }
    packaging {
        resources {
            excludes += setOf("/META-INF/**")
        }
    }
    signingConfigs {
        create("release") {
            // Secrets come from the private LFS repo's signing/*.env file.
            storeFile = providers.environmentVariable("LSPLUS_KEYSTORE").orNull?.let(::file)
            storePassword = providers.environmentVariable("LSPLUS_STORE_PASSWORD").orNull
            keyAlias = providers.environmentVariable("LSPLUS_KEY_ALIAS").orNull ?: "lspplus"
            keyPassword = providers.environmentVariable("LSPLUS_KEY_PASSWORD").orNull
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = if (providers.environmentVariable("LSPLUS_KEYSTORE").orNull != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.foundation:foundation:1.12.1")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("top.yukonga.miuix.kmp:miuix-ui:0.9.4")
    implementation("top.yukonga.miuix.kmp:miuix-icons:0.9.4")
    implementation("top.yukonga.miuix.kmp:miuix-preference:0.9.4")
}
