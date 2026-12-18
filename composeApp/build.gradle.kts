@file:OptIn(ExperimentalWasmDsl::class)

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.zachvlat.panapp.shared"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = libs.versions.android.minSdk.get().toInt()
        androidResources.enable = true
        withHostTest {}
    }

    wasmJs {
        outputModuleName = "composeApp"
        browser()
        binaries.executable()
    }
    js {
        outputModuleName = "composeApp"
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.coil.compose)
            implementation(libs.coil.ktor)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.resources)
            implementation(libs.coroutines.core)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kotlinx.datetime)
            implementation(libs.ktor.content.negotiation)
            implementation(libs.ktor.core)
            implementation(libs.ktor.serialization.json)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.navigation.compose)
            implementation(libs.serialization.json)
            implementation(libs.settings)
        }
        androidMain.dependencies {
            implementation(libs.ktor.okhttp)
        }
        webMain.dependencies {
            implementation(libs.ktor.js)
            // Version 3 needs a newer @js-joda/core than kotlinx-datetime brings.
            npm("@js-joda/timezone", "2.23.0")
            implementation(libs.kotlinx.browser)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
            implementation(libs.ktor.mock)
            implementation(libs.settings.test)
        }
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTest>().configureEach {
    useMocha { timeout = "30s" }
}

compose.resources {
    packageOfResClass = "com.zachvlat.panapp.resources"
}
