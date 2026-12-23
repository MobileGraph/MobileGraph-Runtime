rootProject.name = "MobileGraphRuntime"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

// Runtime library modules
include(":runtime-common")
include(":runtime-core")
include(":runtime-backends")
include(":runtime-backends:runtime-backend-mock")
include(":runtime-backends:runtime-backend-llama")
include(":runtime-backends:runtime-backend-llama-native")
include(":runtime-backends:runtime-backend-litert")
include(":runtime-models")
include(":runtime-api")
include(":runtime-server")

// Application
include(":androidApp")