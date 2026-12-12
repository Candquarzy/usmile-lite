pluginManagement {
    repositories {
        google {
            content { includeGroupByRegex("com\\.android.*|androidx.*|com\\.google.*") }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content { includeGroupByRegex("com\\.android.*|androidx.*|com\\.google.*") }
        }
        mavenCentral()
    }
}
rootProject.name = "usmile-lite"
include(":app")
