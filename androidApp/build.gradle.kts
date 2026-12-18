plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.zachvlat.panapp"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.zachvlat.panapp"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 100
        versionName = "6.0.0"
    }

    buildFeatures { buildConfig = true }
    // java.time on Android 7, for kotlinx-datetime.
    compileOptions { isCoreLibraryDesugaringEnabled = true }

    buildTypes {
        debug {
            buildConfigField("String", "DATA_URL", "\"https://raw.githubusercontent.com/zachvlat/panapp/master/assets\"")
        }
        release {
            buildConfigField("String", "DATA_URL", "\"https://raw.githubusercontent.com/zachvlat/panapp/master/assets\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar)
    implementation(project(":composeApp"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.splashscreen)
    implementation(libs.compose.ui)
}
