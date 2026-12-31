pluginManagement {
    // The R8 that comes with Android Gradle plugin 8.5.2 often fails a release build with a
    // ConcurrentModificationException. Fixed since R8 8.5.41; remove this after updating the plugin.
    buildscript {
        repositories {
            maven("https://storage.googleapis.com/r8-releases/raw") { content { includeModule("com.android.tools", "r8") } }
        }
        dependencies { classpath("com.android.tools:r8:8.5.51") }
    }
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
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "GitaApp"
include(":app")
