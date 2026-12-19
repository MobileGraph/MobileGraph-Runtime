plugins {
    id("mobilegraph.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.runtimeCommon)
            implementation(projects.runtimeCore)
            implementation(projects.runtimeBackends)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
