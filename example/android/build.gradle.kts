import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// The key of the published app stays out of the repository. Without it assembleRelease leaves the app unsigned.
val signing = Properties().apply {
    rootProject.file("keystore/keystore.properties").takeIf { it.isFile }?.inputStream()?.use(::load)
}

android {
    namespace = "com.eggfine.flymex.example"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.eggfine.flymex.example"
        minSdk = 26
        targetSdk = 37
        // The version of the library, see flymex/build.gradle.kts. The code goes up with every release.
        versionCode = 2
        versionName = "0.2.0"
    }

    signingConfigs {
        if (!signing.isEmpty) create("release") {
            storeFile = rootProject.file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(project(":example:shared"))
    implementation(libs.androidx.activity.compose)
}
