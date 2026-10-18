// ============================================================================
// ============================================================================
pluginManagement {
    repositories {
        google()
        mavenCentral()
        google()
        mavenCentral()
        maven("https://jitpack.io")
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

rootProject.name = "Deluge Launcher"
include(":app")
include(":baselineprofile")
