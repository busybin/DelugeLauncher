// ============================================================================
// ============================================================================
pluginManagement {
    repositories {
        google()
        mavenCentral()
        google()
        mavenCentral()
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
    }
}

rootProject.name = "Deluge Launcher"
include(":app")
include(":baselineprofile")
