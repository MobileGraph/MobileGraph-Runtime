cmake_minimum_required(VERSION 3.22.1)
project("mobilegraph-llama")

set(LLAMA_DIR "${CMAKE_CURRENT_SOURCE_DIR}/external/llama.cpp")

# Configure llama.cpp
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "llama.cpp: build examples" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "llama.cpp: build tests" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "llama.cpp: build server" FORCE)

add_subdirectory(${LLAMA_DIR} llama.cpp)

add_library(mobilegraph-llama SHARED
    llama-jni.cpp
)

target_include_directories(mobilegraph-llama PRIVATE
    ${LLAMA_DIR}/include
    ${LLAMA_DIR}/common
    ${LLAMA_DIR}/ggml/include
)

target_link_libraries(mobilegraph-llama
    llama
    ggml
    ggml-base
    log
    android
)
