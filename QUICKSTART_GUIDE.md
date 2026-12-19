# MobileGraph Runtime — Developer Onboarding & Quick Start Guide

---

## 📌 Executive Summary

**MobileGraph Runtime** is an on-device AI inference runtime for Android and iOS built with **Kotlin Multiplatform (KMP)**. It exposes local Large Language Models (LLMs) via a standard **OpenAI-compatible REST API** (`/v1/chat/completions`, `/v1/models`, `/v1/embeddings`).

Existing applications or OpenAI-compatible clients (e.g., LangChain, MobileGraph SDK, or simple `curl` commands) can talk to `http://localhost:8080` without knowing whether inference is happening on cloud servers or locally on-device.

---

## 🏗️ Project Architecture & Module Overview

The project uses **Clean Architecture** with strict dependency layering (inner layers never depend on outer layers).

```
androidApp (Demo / Client)
   │
   ▼
runtime-server (Ktor CIO HTTP Server & Composition Root)
   ├── runtime-api (OpenAI Request/Response Schemas, SSE Formatting, Validation)
   ├── runtime-core (Domain Models, Service Contracts: GenerationService, ModelService)
   ├── runtime-models (Model Lifecycle Management: ModelManager, ModelRepository)
   └── runtime-backends (Inference Abstraction & Implementations)
         ├── runtime-backend-mock (Mock backend for testing)
         ├── runtime-backend-llama (KMP Kotlin Backend, Prompt Formatting, Native Wrapper)
         └── runtime-backend-llama-native (C++ CMake Layer, JNI, Vulkan, llama.cpp Git Submodule)
   └── runtime-common (Foundation: Exceptions, Logger, Clock, ByteSize)
```

### Module Responsibilities:

| Module | Target | Responsibilities |
| :--- | :--- | :--- |
| `runtime-common` | Common | Sealed `RuntimeException` hierarchy, `ByteSize`, `RuntimeClock`, `RuntimeLogger`, UUID generator. |
| `runtime-core` | Common | OpenAI domain models (`ChatCompletionRequest`, `GenerationParams`, `ChatMessage`), service interfaces. |
| `runtime-api` | Common | Request validation (`RequestValidator`), Server-Sent Events formatting (`SSEFormatter`), `ErrorMapper`. |
| `runtime-backends` | Common | `InferenceBackend` interface, `BackendConfig`, `BackendHealth`, `BackendRegistry`, `BackendFactory`. |
| `runtime-backend-mock` | Common | Mock backend producing delayed fake streaming tokens for testing without native binaries. |
| `runtime-backend-llama` | KMP | `LlamaBackend`, `PromptFormatter` (ChatML, Llama3), `LlamaNativeWrapper` (expect/actual). |
| `runtime-backend-llama-native` | Android/C++ | `llama-jni.cpp`, `CMakeLists.txt`, `external/llama.cpp` submodule, Vulkan GPU compilation flags. |
| `runtime-models` | Common | `ModelManager` (state machine: Idle/Loading/Ready/Error), `ModelRepository`, `ModelDescriptor`. |
| `runtime-server` | Common | Ktor CIO embedded server, route handlers, composition root wiring all subsystems manually. |
| `androidApp` | Android | Demo `MainActivity` launching `RuntimeServer` on `0.0.0.0:8080`. |

---

## 🚀 Key Implemented Features

### 1. `llama.cpp` Native Integration
* **GGUF Support:** Full support for loading quantized GGUF models.
* **JNI & CMake:** C++ JNI bridge (`llama-jni.cpp`) compiled via Android NDK and CMake.
* **Submodule Location:** `runtime-backends/runtime-backend-llama-native/src/main/cpp/external/llama.cpp`.

### 2. GPU Acceleration (Vulkan)
* Configured CMake with `-DGGML_VULKAN=ON`.
* Added `useGpu` and `gpuLayers` (offloading layers to VRAM) in `BackendConfig`.
* Passed `n_gpu_layers` directly to `llama_model_params`.

### 3. Advanced Sampling Pipeline
* Implemented `llama_sampler_chain` in C++ supporting:
  * **Temperature**: Controls randomness.
  * **Top-K**: Filters to top $K$ likely tokens.
  * **Top-P (Nucleus)**: Filters cumulative probability threshold.
  * **Repetition Penalty**: Avoids word loops.
  * **Seed**: Enables reproducible outputs.

### 4. Real-time Streaming (SSE)
* Tokens are emitted token-by-token from C++ via JNI callbacks into Kotlin `Flow<GenerationToken>`.
* Formatted as Server-Sent Events (`data: {...}\n\n`) matching OpenAI's streaming API.

### 5. Prompt Templating (`PromptFormatter`)
* Converts OpenAI `List<ChatMessage>` into raw prompt formats recognized by LLMs:
  * **ChatML**: `<|im_start|>user\n...<|im_end|>\n<|im_start|>assistant\n`
  * **Llama 3**: `<|begin_of_text|><|start_header_id|>user...`

### 6. Model Auto-Discovery & Reference-Counted Idle Unloader
* **`FileSystemModelRepository`**: Auto-scans storage directories (`appFilesDir`, `Downloads`) for `.gguf` models and exposes them via `GET /v1/models`.
* **`IdleModelUnloader`**: Uses reference counting for in-flight requests and automatically frees C++ RAM after 5 minutes of inactivity.
* **Transparent Auto-Reloading**: Automatically re-loads idle models on demand when a new `POST /v1/chat/completions` request arrives.

---

## 💡 Core AI Concepts Reference (For Quick Recall)

### 1. The Inference Loop
1. **Tokenization:** Text string -> Token integers (`"Hello"` -> `[15432]`).
2. **Layer Processing:** Numbers pass through the 32 "floors" (layers) of model weights on CPU/GPU.
3. **Probability Distribution:** Model computes probabilities for all vocabulary tokens.
4. **Sampling:** Picks the next token based on `temperature`, `top_p`, `top_k`.
5. **Autoregression:** Appends the chosen token to prompt and repeats until an End-of-Generation (EOG) token is emitted.

### 2. GPU Acceleration (`gpuLayers`)
* **Concept:** Moving model layers from CPU to GPU (Vulkan/Metal).
* **`gpuLayers = 0`**: 100% CPU processing (slower, cooler, uses low RAM).
* **`gpuLayers = 32`**: 100% GPU offload (fastest, requires sufficient VRAM).

### 3. Key Configuration Parameters (`BackendConfig`)
* `threadCount` (default: `4`): Number of CPU worker threads.
* `contextLength` (default: `4096`): Total token limit for prompt + response (RAM dependent).
* `useGpu` / `gpuLayers`: Controls GPU offloading.
* `batchSize` (default: `512`): Number of prompt tokens processed per step during initial scan.
* `useMmap` (default: `true`): Maps model from storage into memory without copying, preventing out-of-memory crashes.

### 4. Sampling Parameters (`GenerationParams`)
* `temperature` (`0.0` - `2.0`): Deterministic (`0.0`) vs creative (`>0.7`).
* `topK` (default: `40`): Restricts choices to top $K$ candidates.
* `topP` (default: `1.0`): Restricts choices to cumulative probability mass $P$.
* `frequencyPenalty`: Punishes exact word repetition.
* `presencePenalty`: Punishes topic repetition.
* `seed`: Locks random number generator for deterministic testing.

### 5. Quantization (`Q4_K_M` vs `Q5_K_S`)
* **Concept:** Compressing 16-bit floating-point weights into 4-bit or 5-bit integers.
* **`Q4_K_M` (4-bit, Medium):** The gold standard for mobile. ~98% baseline intelligence at 1/4th the RAM footprint.
* **`Q5_K_S` (5-bit, Small):** Slightly higher accuracy, requires ~25% more RAM.

---

## ⚠️ Critical Troubleshooting & Windows Setup Notes

### 1. Windows Long Path Fix (`MAX_PATH`)
If Git fails to clone submodules with `Filename too long`:
```powershell
# Enable in Git
git config --global core.longpaths true
git config core.longpaths true

# Enable in Windows Registry (PowerShell as Admin)
New-ItemProperty -Path "HKLM:\System\CurrentControlSet\Control\FileSystem" -Name "LongPathsEnabled" -Value 1 -PropertyType DWORD -Force
```

### 2. Native Submodule Maintenance
To sync the `llama.cpp` submodule after cloning or pulling changes:
```bash
git submodule update --force --init --recursive
```

---

## 🏁 Quick Start: Running the Server

### 1. Starting the Server in Code

```kotlin
val config = RuntimeConfig(
    host = "0.0.0.0",
    port = 8080,
    threadCount = 4,
    contextLength = 2048
)

val server = RuntimeServer(config) {
    registerBackend("mock", MockBackendFactory())
    registerBackend("llama", LlamaBackendFactory())
}

server.start()

// Register & Load a GGUF model
server.loadModel("my-model", "llama")
```

### 2. Testing Endpoints via cURL

```bash
# 1. List Models
curl http://localhost:8080/v1/models

# 2. Chat Completion (Non-Streaming)
curl http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "my-model",
    "messages": [{"role": "user", "content": "Explain gravity in one sentence."}],
    "temperature": 0.7,
    "top_p": 0.9
  }'

# 3. Chat Completion (Streaming SSE)
curl http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "my-model",
    "messages": [{"role": "user", "content": "Write a short poem."}],
    "stream": true
  }'
```

---

## 📋 Current Progress & Roadmap Summary

- **Phase 1 — Foundation:** ✅ Completed (OpenAI REST API, SSE Streaming, Ktor CIO, Backend Abstraction, Llama.cpp GGUF Backend, GPU Vulkan, Advanced Samplers, Android Demo App).
- **Phase 2 — Core Features (Next):**
  - [ ] Model Repository Auto-Discovery (Scanning device storage for `.gguf` files).
  - [ ] Model Download Manager (HuggingFace Integration).
  - [ ] Session Management & KV Cache Reuse.
  - [ ] Idle Model Unloading.
- **Phase 3 — Multiple Backends:**
  - [ ] MediaPipe Backend.
  - [ ] iOS Sample App & Metal GPU Acceleration.
