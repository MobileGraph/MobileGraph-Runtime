# Building On-Device LLM Applications with MobileGraph Runtime: HTTP REST & Direct Kotlin SDK

*Run 100% private, offline Large Language Models locally on Android and iOS devices using standard OpenAI REST API calls or direct in-memory Kotlin SDK calls.*

---

## Introduction

In the rapidly evolving landscape of Generative AI, sending user data to cloud APIs (like OpenAI or Anthropic) introduces significant challenges: **latency**, **high recurring costs**, **network dependency**, and **privacy concerns**.

What if your mobile app could run a 1.5B or 3B parameter Large Language Model **locally on the user's smartphone**, completely offline, using your choice of two architectures?
1. **OpenAI-Compatible HTTP REST Server** (`runtime-server`): Exposes standard `/v1/chat/completions` REST endpoints over `http://localhost:8080`.
2. **Direct In-Process Kotlin SDK** (`runtime-backends`): Embeds native C++ AI engines directly into your app with **0ms HTTP serialization overhead** using Kotlin Coroutines (`Flow<GenerationToken>`).

---

## 🏗️ Architectural Overview

```mermaid
flowchart TD
    Client[Integration Approach Choice] --> Approach1[Approach 1: HTTP REST Server]
    Client --> Approach2[Approach 2: Direct In-Process Kotlin SDK]
    
    Approach1 --> Server[RuntimeServer - Ktor CIO :8080]
    Approach2 --> SDK[Direct Kotlin Memory Call]
    
    Server --> Core[GenerationService & ModelManager]
    SDK --> Core
    
    Core --> Llama[runtime-backend-llama / runtime-backend-litert]
    Llama --> Native[C++ Engine: llama.cpp / LiteRT-LM]
    Native --> Model[Local .gguf / .bin Model File]
```

---

## 🚀 Integration Approach 1: OpenAI-Compatible REST Server

Ideal for applications requiring OpenAI SDK drop-in compatibility, multi-process apps, Python scripts, or WebViews.

### Step 1: Add Gradle Dependencies

Add `runtime-server` and your desired backend module to `build.gradle.kts`:

```kotlin
dependencies {
    // Ktor HTTP REST Server + OpenAI API layer
    implementation("io.mobilegraph.runtime:runtime-server:0.1.0-alpha01")
    
    // Native LLM Inference Engines
    implementation("io.mobilegraph.runtime:runtime-backend-llama:0.1.0-alpha01")
    implementation("io.mobilegraph.runtime:runtime-backend-litert:0.1.0-alpha01")
}
```

### Step 2: Start the REST Server & Load Model

```kotlin
import io.mobilegraph.runtime.server.RuntimeServer
import io.mobilegraph.runtime.backends.llama.LlamaBackendFactory
import io.mobilegraph.runtime.core.domain.RuntimeConfig

// 1. Configure the runtime server
val config = RuntimeConfig(
    host = "0.0.0.0",
    port = 8080,
    threadCount = 6,     // Performance cores
    contextLength = 2048 // Token memory window
)

// 2. Instantiate and configure backends
val server = RuntimeServer(config) {
    registerBackend("llama", LlamaBackendFactory())
    addModelDirectory("/sdcard/Download")
}

// 3. Start server and load model
server.start(wait = false)
server.loadModel("qwen2.5-1.5b-instruct-q4_k_m")
```

### Step 3: Send Requests via cURL / OpenAI Client

```bash
curl http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "qwen2.5-1.5b-instruct-q4_k_m",
    "messages": [{"role": "user", "content": "Explain relativity in one sentence."}],
    "stream": true
  }'
```

---

## ⚡ Integration Approach 2: Direct In-Process Kotlin SDK (No HTTP Server)

Ideal for single-process mobile apps seeking **maximum performance, zero latency, and zero network port binding**.

### Step 1: Add Gradle Dependencies

Only include the core backend module (`runtime-backend-llama` or `runtime-backend-litert`). **No Ktor HTTP server dependency is required!**

```kotlin
dependencies {
    // Direct in-memory Kotlin SDK (Zero HTTP Server overhead!)
    implementation("io.mobilegraph.runtime:runtime-backend-llama:0.1.0-alpha01")
}
```

### Step 2: Direct In-Memory Inference in Kotlin

```kotlin
import io.mobilegraph.runtime.backends.llama.LlamaBackend
import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams

// 1. Direct SDK Initialization (No Ktor, No Port Binding)
val backend = LlamaBackend()

// 2. Load Model directly from storage
backend.loadModel(
    modelPath = "/sdcard/Download/qwen2.5-1.5b-instruct-q4_k_m.gguf",
    config = BackendConfig(
        threadCount = 6,
        contextLength = 2048,
        useGpu = true,
        gpuLayers = 32
    )
)

// 3. Direct In-Memory Token Streaming via Kotlin Flow
val messages = listOf(
    ChatMessage(role = ChatMessage.Role.USER, content = "Explain on-device AI in one sentence.")
)

scope.launch {
    backend.generateStream(messages, GenerationParams(temperature = 0.7)).collect { token ->
        print(token.text) // Direct in-memory token callback!
    }
}
```

---

## 📊 Comparison Matrix: REST Server vs. Direct SDK

| Feature | Approach 1: HTTP REST Server (`runtime-server`) | Approach 2: Direct Kotlin SDK (`runtime-backend-llama`) |
| :--- | :--- | :--- |
| **Transport Layer** | HTTP REST / SSE (`http://localhost:8080`) | In-Memory Kotlin Coroutines (`Flow<GenerationToken>`) |
| **Gradle Dependency** | `runtime-server` + `runtime-backend-llama` | `runtime-backend-llama` (No Ktor needed!) |
| **Latency Overhead** | ~0.5ms HTTP serialization overhead | **0ms overhead** (Direct C++/Kotlin pointer calls) |
| **Use Cases** | Drop-in OpenAI SDK replacement, multi-process apps | Embedded single-app AI, maximum speed, tight UI binding |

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

Whether you choose the **OpenAI-compatible HTTP REST Server** for drop-in compatibility or the **Direct In-Process Kotlin SDK** for zero-latency performance, MobileGraph Runtime empowers you to build fast, private, offline Generative AI applications on mobile hardware.
