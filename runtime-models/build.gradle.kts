plugins {
    id("mobilegraph.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.runtimeCommon)
            api(projects.runtimeCore)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.cio)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}
