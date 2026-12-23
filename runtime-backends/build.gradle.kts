plugins {
    id("mobilegraph.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.runtimeCommon)
            api(projects.runtimeCore)
            api(projects.runtimeModels)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(projects.runtimeBackends.runtimeBackendMock)
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
