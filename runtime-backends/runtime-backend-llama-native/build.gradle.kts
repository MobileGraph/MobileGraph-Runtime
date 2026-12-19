plugins {
    alias(libs.plugins.androidLibrary)
}

android {
    namespace = "io.mobilegraph.runtime.backends.llama.nativelib"
    compileSdk = 36

    defaultConfig {
        minSdk = 24

        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }

        externalNativeBuild {
            cmake {
                arguments +=
                    listOf(
                        "-DCMAKE_BUILD_TYPE=Release",
                        "-DGGML_NATIVE=OFF",
                        "-DGGML_BACKEND_DL=OFF",
                        "-DGGML_CPU_ALL_VARIANTS=OFF",
                        "-DGGML_LLAMAFILE=OFF",
                        "-DLLAMA_BUILD_EXAMPLES=OFF",
                        "-DLLAMA_BUILD_TESTS=OFF",
                        "-DLLAMA_BUILD_SERVER=OFF",
                    )
                cppFlags += listOf("-O3", "-fno-finite-math-only")
                cFlags += listOf("-O3", "-fno-finite-math-only")
            }
        }
    }

    externalNativeBuild {
        cmake {
            path(file("src/main/cpp/CMakeLists.txt"))
            version = "3.22.1"
        }
    }
}
