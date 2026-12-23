plugins {
    id("mobilegraph.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.runtimeCommon)
            api(projects.runtimeCore)
            api(projects.runtimeBackends)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }
        androidMain.dependencies {
            compileOnly(projects.runtimeCommon)
            implementation(libs.litertlm.android)
            implementation(libs.kotlinx.coroutines.android)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
