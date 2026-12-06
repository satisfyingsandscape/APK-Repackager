pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Use Google's read-only Maven Central mirror first to avoid transient
        // Maven Central HTTP 429 rate limits in CI. Keep Central as fallback.
        maven {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        mavenCentral()
        maven {
            url = uri("https://jitpack.io")
            content { includeGroup("com.github.iBotPeaches.smali") }
        }
    }
}
rootProject.name = "APK-Repackager"
include(":app")
