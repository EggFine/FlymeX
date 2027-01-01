import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

group = "com.eggfine.flymex"
version = libs.versions.flymex.get()

kotlin {
    android {
        namespace = "com.eggfine.flymex"
        compileSdk {
            version = release(37) { minorApiLevel = 2 }
        }
        minSdk = 26
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    // Windows, macOS and Linux. Also lets the components be tested and looked at without a phone.
    jvm("desktop") {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    // iPhone and iPad
    iosArm64()
    iosSimulatorArm64()
    // macOS without a JVM
    macosArm64()
    listOf(wasmJs(), js()).forEach {
        it.browser { testTask { useKarma { useChromeHeadless() } } }
        // Only for the tests, which find Skia no other way: https://youtrack.jetbrains.com/issue/CMP-4906
        it.binaries.executable()
    }

    // skikoMain is every platform but Android. There Compose draws everything itself.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("skiko") {
                withJvm()
                group("apple")
                group("web")
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.foundation)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core)
        }
        // They run on the desktop, in a browser, on macOS and in the simulator of an iPhone. desktopTest has those that need a JVM.
        getByName("skikoTest").dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
        }
    }
}

tasks.withType<Test>().configureEach { maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 6) }
