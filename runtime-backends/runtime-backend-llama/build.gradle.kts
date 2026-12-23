plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    id("com.android.kotlin.multiplatform.library")
}

kotlin {
    androidLibrary {
        namespace = "io.mobilegraph.runtime.backends.llama"
        compileSdk = 36
        minSdk = 24
    }

    val iosTargets = listOf(iosArm64(), iosSimulatorArm64())

    iosTargets.forEach { target ->
        target.compilations.getByName("main") {
            val llama by cinterops.creating {
                definitionFile.set(project.file("src/nativeInterop/cinterop/llama.def"))

                val nativeModulePath = "../../runtime-backend-llama-native/src/main/cpp/external/llama.cpp"
                includeDirs {
                    allHeaders(file("$nativeModulePath/include"))
                    allHeaders(file("$nativeModulePath/ggml/include"))
                }

                compilerOpts("-framework", "Metal", "-framework", "MetalPerformanceShaders", "-framework", "Foundation")
                linkerOpts("-framework", "Metal", "-framework", "MetalPerformanceShaders", "-framework", "Foundation")
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.runtimeCommon)
            implementation(projects.runtimeCore)
            implementation(projects.runtimeBackends)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        androidMain.dependencies {
            implementation(projects.runtimeBackends.runtimeBackendLlamaNative)
        }
    }
}
