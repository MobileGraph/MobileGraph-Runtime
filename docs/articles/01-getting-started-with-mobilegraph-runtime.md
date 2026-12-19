# Building On-Device LLM Applications with MobileGraph Runtime & OpenAI API

*Run 100% private, offline Large Language Models locally on Android and iOS devices using standard OpenAI REST API calls.*

---

## Introduction

In the rapidly evolving landscape of Generative AI, sending user data to cloud APIs (like OpenAI or Anthropic) introduces significant challenges: **latency**, **high recurring costs**, **network dependency**, and **privacy concerns**.

What if your mobile app could run a 1.5B or 3B parameter Large Language Model **locally on the user's smartphone**, completely offline, while using the exact same `POST /v1/chat/completions` API schema you already know?

That is the core mission of **MobileGraph Runtime** — an enterprise-grade, Kotlin Multiplatform (KMP) on-device AI runtime that embeds a local C++ inference engine (`llama.cpp`) behind a lightweight Ktor HTTP REST server.

---

## 🏗️ Architectural Overview

MobileGraph Runtime acts as a local proxy between your mobile app and local GGUF models stored on device disk.

```mermaid
flowchart TD
    App[Your Mobile App / OpenAI Client] -->|HTTP REST / SSE| Server[Embedded Ktor CIO Server :8080]
    Server -->|Router| API[OpenAI API Schema & Validator]
    API -->|Service Layer| Core[GenerationService & RequestQueue]
    Core -->|Backend Adapter| Llama[LlamaBackend KMP Wrapper]
    Llama -->|JNI / CInterop| Native[llama-jni.cpp / llama.cpp Engine]
    Native -->|Vulkan / CPU| Model[Local .gguf Model File]
```

### Key Architectural Layers:
1. **`runtime-server`**: Embedded lightweight Ktor CIO HTTP server running on `http://localhost:8080`.
2. **`runtime-api`**: Validates request payloads and formats token streams as **Server-Sent Events (SSE)**.
3. **`runtime-core`**: Manages the request queue (backpressure), sliding window context, and memory safety.
4. **`runtime-backends`**: Abstraction layer allowing plug-and-play inference engines (llama.cpp, MediaPipe, ONNX).
5. **`runtime-backend-llama` & `runtime-backend-llama-native`**: Kotlin wrapper and native C++ JNI bridge with **Release-mode vector math optimizations (`-O3`)** and **Vulkan GPU acceleration**.

---

## 🚀 Quick Start Guide

### Step 1: Add Dependencies

Add MobileGraph Runtime to your Android / KMP project's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("io.mobilegraph.runtime:runtime-server:0.1.0-alpha01")
    implementation("io.mobilegraph.runtime:runtime-backend-llama:0.1.0-alpha01")
}
```

### Step 2: Initialize & Start the Runtime Server

```kotlin
import io.mobilegraph.runtime.server.RuntimeServer
import io.mobilegraph.runtime.backends.llama.LlamaBackendFactory
import io.mobilegraph.runtime.core.domain.RuntimeConfig

// 1. Configure the runtime for mobile hardware
val config = RuntimeConfig(
    host = "0.0.0.0",
    port = 8080,
    threadCount = 6,     // Utilize performance cores (e.g. Snapdragon 8 Gen 3)
    contextLength = 2048 // Token memory window
)

// 2. Instantiate and configure backends
val server = RuntimeServer(config) {
    registerBackend("llama", LlamaBackendFactory())
    
    // Add storage search directories for model auto-discovery
    addModelDirectory("/sdcard/Download")
    addModelDirectory(context.getExternalFilesDir(null)?.absolutePath ?: "")
}

// 3. Start the server non-blockingly
server.start(wait = false)

// 4. Load a local GGUF model into memory
server.loadModel("qwen2.5-1.5b-instruct-q4_k_m", "llama")
```

### Step 3: Send OpenAI-Compatible Requests

Once running, any standard HTTP client or cURL command can interact with the server:

#### Non-Streaming Chat Completion:
```bash
curl http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "qwen2.5-1.5b-instruct-q4_k_m",
    "messages": [
      {"role": "user", "content": "Explain gravity in one simple sentence."}
    ],
    "temperature": 0.7
  }'
```

#### Streaming Token Response (Server-Sent Events):
```bash
curl http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "qwen2.5-1.5b-instruct-q4_k_m",
    "messages": [
      {"role": "user", "content": "Write a short poem about mobile AI."}
    ],
    "stream": true
  }'
```

---

## ⚡ Performance Benchmarks on Real Hardware

Tested with **Qwen 2.5 1.5B Instruct (Q4_K_M)**:

| Device | Processor | Threads | TTFT (Time To First Token) | Speed (TPS)       |
| :--- | :--- | :--- |:---------------------------|:------------------|
| **Samsung Galaxy S24 Ultra** | Snapdragon 8 Gen 3 | 6 | **700 ms**                 | **30 tokens/sec** |
| **Samsung Galaxy S21 FE** | Exynos 2100 | 4 | **1200 ms**                | **15 tokens/sec** |
| **Pixel 8 Pro** | Tensor G3 | 4 | **800 ms**                 | **18 tokens/sec** |

*Note: With `-O3` Release-mode compiler optimizations and 64-bit ABI vector flags (`arm64-v8a`), inference speeds reach up to **8x faster** than unoptimized debug builds.*

---

## 💡 Summary

MobileGraph Runtime bridges the gap between high-level mobile applications and low-level native AI execution. By leveraging Kotlin Multiplatform, C++ vectorization, and OpenAI compatibility, you can deliver private, blazing-fast AI features directly on your users' smartphones.
