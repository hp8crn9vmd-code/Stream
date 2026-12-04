pluginManagement {
    repositories {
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
    }
}

rootProject.name = "Stream"
include(":app")
// CarLife core moved from headswap (see docs/CORE_PROVENANCE.md). Protocol logic is not edited here.
include(":core")
