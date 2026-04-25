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

    plugins {
        // Google Services plugin for Firebase (if needed)
        id("com.google.gms.google-services") version "4.4.1"
    }
}

dependencyResolutionManagement {
    // IMPORTANT: change FAIL_ON_PROJECT_REPOS → PREFER_SETTINGS
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)

    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "GateSecure"
include(":app")
