import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "com.eggfine.flymex.example.shared"
        compileSdk {
            version = release(37) { minorApiLevel = 2 }
        }
        minSdk = 26
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    jvm("desktop") {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    // Xcode puts this framework into the app, see example/ios
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "Gallery"
            isStatic = true
        }
    }
    macosArm64 {
        binaries.executable { entryPoint = "com.eggfine.flymex.example.main" }
    }
    listOf(wasmJs(), js()).forEach {
        it.outputModuleName.set("gallery")
        it.browser { commonWebpackConfig { outputFileName = "gallery.js" } }
        it.binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":flymex"))
            implementation(libs.navigationevent.compose)
        }
        getByName("desktopTest").dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
        }
    }
}

// The pictures of the gallery, see GalleryScreenshot
val desktopTest = tasks.named<Test>("desktopTest") {
    outputs.dir(layout.buildDirectory.dir("screenshots"))
    // ComponentsTest reads the library
    inputs.files(rootProject.file("flymex/src"), rootProject.file("example/android/src/main/kotlin")).withPathSensitivity(PathSensitivity.RELATIVE)
    exclude("**/*ReadmeImages*")
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(3, 10)
}

tasks.register<Test>("readmeImages") {
    group = "documentation"
    description = "Draws the pictures of the README into docs/images, and the launcher icon. Needs the fonts Roboto and Noto Sans CJK SC."
    val test = desktopTest.get()
    testClassesDirs = test.testClassesDirs
    classpath = test.classpath
    include("**/*ReadmeImages*")
    outputs.upToDateWhen { false }
    maxParallelForks = 4
}

compose.desktop {
    application {
        mainClass = "com.eggfine.flymex.example.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "FlymeX"
            packageVersion = libs.versions.flymex.get()
            vendor = "EggFine"
            description = "The components of FlymeX, each on a page of its own"
            macOS {
                // A disk image refuses a version that begins with 0. The workflow writes the real one into the app.
                packageVersion = "1.0.0"
                bundleID = "com.eggfine.flymex.example"
                iconFile = file("icons/flymex.icns")
            }
            windows {
                iconFile = file("icons/flymex.ico")
                menu = true
                shortcut = true
                // Needs no administrator
                perUserInstall = true
                // Stays the same, so that a new version takes the place of the old one
                upgradeUuid = "01EDE9EB-9953-42B8-9CF9-090BF731E266"
            }
            linux {
                packageName = "flymex-gallery"
                iconFile = file("src/desktopMain/resources/icon.png")
                shortcut = true
                menuGroup = "Development"
            }
        }
    }
    nativeApplication {
        targets(kotlin.targets.getByName("macosArm64"))
        distributions {
            targetFormats(TargetFormat.Dmg)
            packageName = "FlymeX"
            packageVersion = "1.0.0"
        }
    }
}
