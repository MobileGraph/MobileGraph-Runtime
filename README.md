# MobileGraph Runtime

**On-device AI inference runtime for Android and iOS with OpenAI-compatible API.**

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.10-purple.svg)](https://kotlinlang.org)
[![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20iOS-green.svg)]()

---

## Overview

MobileGraph Runtime is an **on-device AI runtime** that executes Large Language Models (LLMs) locally on Android and iOS devices and exposes them through a standard **OpenAI-compatible REST API**.

Applications don't need to know whether a model runs in OpenAI, Gemini, Anthropic, or locally on-device. They simply call a standard OpenAI endpoint.

```
Your App → OpenAI Client → http://localhost:8080/v1/chat/completions → Local LLM
```

## Key Features

- 🔌 **OpenAI-Compatible API** — `POST /v1/chat/completions`, `POST /v1/embeddings`, `GET /v1/models`
- 📱 **Mobile-First** — Built with Kotlin Multiplatform for Android and iOS
- 🔒 **Privacy-First** — All inference happens on-device, no data leaves the phone
- 🌐 **Offline-First** — Works without internet connectivity
- ⚡ **Streaming** — Server-Sent Events (SSE) for real-time token streaming
- 🧩 **Pluggable Backends** — Abstract interface for llama.cpp, MediaPipe, ONNX, and more
- 🏗️ **Clean Architecture** — Modular, testable, enterprise-grade codebase

## Architecture

```
Application
    │
    ▼
OpenAI Compatible Client
    │
HTTP REST API (Ktor CIO)
    │
    ▼
┌─────────────────────────────────────┐
│       MobileGraph Runtime           │
├─────────────────────────────────────┤
│  runtime-server    (HTTP + Routing) │
│  runtime-api       (OpenAI Schema)  │
│  runtime-core      (Business Logic) │
│  runtime-backends  (Abstraction)    │
│  runtime-models    (Model Mgmt)     │
│  runtime-common    (Utilities)      │
└─────────────────────────────────────┘
    │
    ▼
Backend Adapter (llama.cpp / MediaPipe / ...)
    │
    ▼
Local AI Model (.gguf / .tflite / .onnx)
```

## Quick Start

### 1. Add Dependencies

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

// build.gradle.kts
dependencies {
    implementation("io.mobilegraph.runtime:runtime-server:0.1.0-alpha01")
    implementation("io.mobilegraph.runtime:runtime-backend-mock:0.1.0-alpha01")
    implementation("io.mobilegraph.runtime:runtime-backend-llama:0.1.0-alpha01")
}
```

### 2. Start the Runtime

```kotlin
import io.mobilegraph.runtime.server.RuntimeServer
import io.mobilegraph.runtime.backends.mock.MockBackendFactory
import io.mobilegraph.runtime.backends.llama.LlamaBackendFactory
import io.mobilegraph.runtime.core.domain.RuntimeConfig

val server = RuntimeServer(
    config = RuntimeConfig(host = "0.0.0.0", port = 8080)
) {
    registerBackend("mock", MockBackendFactory())
    registerBackend("llama", LlamaBackendFactory())
}

server.start()
server.loadModel("my-model", "llama")
```

### 3. Use Any OpenAI Client

```bash
# List models
curl http://localhost:8080/v1/models

# Chat completion
curl http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "my-model",
    "messages": [{"role": "user", "content": "Hello!"}]
  }'

# Streaming
curl http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "my-model",
    "messages": [{"role": "user", "content": "Hello!"}],
    "stream": true
  }'
```

## Module Structure

| Module | Description |
|:--|:--|
| `runtime-common` | Shared utilities, logging, error types |
| `runtime-core` | Domain models, service interfaces |
| `runtime-backends` | Backend abstraction (`InferenceBackend` interface) |
| `runtime-backend-mock` | Mock backend for unit testing |
| `runtime-backend-llama` | KMP wrapper for llama.cpp, prompt formatters, native binding |
| `runtime-backend-llama-native` | C++ CMake layer, JNI, Vulkan GPU flags, llama.cpp submodule |
| `runtime-models` | Model management and discovery |
| `runtime-api` | OpenAI API mapping and validation |
| `runtime-server` | Ktor HTTP server and composition root |
| `build-logic` | Gradle convention plugins |

## API Endpoints

| Method | Endpoint | Description |
|:--|:--|:--|
| `GET` | `/v1/models` | List available models |
| `GET` | `/v1/models/{id}` | Get model details |
| `POST` | `/v1/chat/completions` | Generate chat completion |
| `POST` | `/v1/embeddings` | Generate embeddings |
| `GET` | `/health` | Health check |
| `GET` | `/ready` | Readiness probe |

## Implementing a Custom Backend

```kotlin
class LlamaCppBackend : InferenceBackend {
    override val info = BackendInfo(
        name = "llama.cpp",
        displayName = "llama.cpp",
        version = "1.0.0",
        capabilities = setOf(
            BackendCapability.CHAT_COMPLETION,
            BackendCapability.STREAMING,
            BackendCapability.GPU_ACCELERATION,
        ),
    )

    override suspend fun loadModel(modelPath: String, config: BackendConfig) {
        // Load GGUF model via JNI/cinterop
    }

    override suspend fun generate(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): GenerationResult {
        // Run inference
    }

    // ... implement remaining methods
}

// Register it
server = RuntimeServer(config) {
    registerBackend("llama.cpp", LlamaCppBackendFactory())
}
```

## Planned Backends

| Backend | Format | Status |
|:--|:--|:--|
| Mock | Any | ✅ Available |
| llama.cpp | GGUF | ✅ Available (Phase 1) |
| MediaPipe | TFLite | 📋 Phase 3 |
| Gemini Nano | — | 📋 Phase 4 |
| ONNX Runtime | ONNX | 📋 Phase 4 |
| ExecuTorch | PTE | 📋 Phase 4 |
| MLX | MLX | 📋 Phase 4 |

## Technology Stack

- **Language:** Kotlin 2.4.10 (Kotlin Multiplatform)
- **HTTP Server:** Ktor 3.5.2 (CIO engine)
- **Serialization:** kotlinx.serialization 1.11.0
- **Coroutines:** kotlinx.coroutines 1.11.0
- **Build:** Gradle Kotlin DSL with version catalog

## Relationship with MobileGraph

| | MobileGraph | MobileGraph Runtime |
|:--|:--|:--|
| **Focus** | AI orchestration | Local inference |
| **Includes** | Agents, chains, RAG, MCP | Model loading, HTTP server |
| **Inference** | Never — delegates via HTTP | Performs inference locally |
| **Communication** | Calls runtime via OpenAI API | Exposes OpenAI-compatible API |

These are independent projects. MobileGraph Runtime can be used by **any** application or framework, not only MobileGraph.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines.

## License

```
Copyright 2024 MobileGraph Contributors

Licensed under the Apache License, Version 2.0
```

See [LICENSE](LICENSE) for details.