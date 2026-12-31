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

    sourceSets {
        commonMain.dependencies {
            api(project(":flymex"))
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
    application { mainClass = "com.eggfine.flymex.example.MainKt" }
}
