pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Projects may add their own: Kotlin does so for the tools that build for the web
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "FlymeX"
include(":flymex")
include(":example:shared")
include(":example:android")
