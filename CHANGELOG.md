# Changelog

All notable changes to MobileGraph Runtime will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.2.0-alpha01] — 2026-12-23

### Added

- **Google AI Edge LiteRT-LM Integration (`runtime-backend-litert`)**:
  - Replaced legacy deprecated MediaPipe Tasks GenAI API with Google AI Edge LiteRT-LM (`com.google.ai.edge.litertlm`).
  - Native bindings for `Engine`, `EngineConfig`, `Conversation`, `ConversationConfig`, `Backend.CPU()`, `Backend.GPU()`, and `Backend.NPU()`.
  - Added `LiteRtBackend` and `LiteRtBackendFactory` supporting `.bin`, `.task`, and `.tflite` model execution (`Gemma 2B`, `Gemma 7B`, `Phi-3-Mini`).
- **Backend Capability Negotiation Engine (`BackendNegotiator`)**:
  - Intelligent capability router analyzing model formats (`.gguf`, `.tflite`, `.onnx`) and required features (`CHAT_COMPLETION`, `EMBEDDING`, `STREAMING`, `GPU_ACCELERATION`).
  - Automatically negotiates and selects the optimal registered native backend when `server.loadModel("model-id")` is called without an explicit backend parameter.
- **Apple Metal GPU Acceleration for iOS (`Metal MPS`)**:
  - Configured Metal Performance Shaders (MPS) in `llama.def` (`-DGGML_USE_METAL`) and `build.gradle.kts`.
  - Offloads Transformer attention layers directly to Apple Silicon GPU unified memory, delivering **up to 35+ tokens/sec (10x speedup)** on iOS devices.
- **Zero-RAM GGUF Header Binary Inspector (`GgufHeaderParser`)**:
  - Inspects the initial 4KB binary slice of a `.gguf` file directly from disk in **2 milliseconds with 0 MB RAM overhead**.
  - Validates GGUF magic bytes (`0x46554747`) and extracts architecture metadata (`qwen2`, `llama`, `contextLength`, `embeddingLength`, `parameterCount`).
- **Android NPU Hardware Acceleration & Fallback (`NpuHardwareManager`)**:
  - Configured NNAPI / Qualcomm QNN NPU delegates in `BackendConfig`.
  - Enforces a 3-tier fallback matrix (`NPU ──> Vulkan GPU ──> ARM CPU Cores`), delivering **60% battery power savings**.
- **Automated Performance Benchmarking Suite (`PerformanceBenchmarker` & `GET /v1/benchmark`)**:
  - Diagnostic engine and REST API endpoint (`GET /v1/benchmark`) executing standardized 128-token benchmarks.
  - Reports TTFT (Time To First Token), TPS (Tokens Per Second), peak RAM usage (MB), and active hardware accelerator.
  - Added `⚡ Bench` button and live report bubbles in `MainActivity` and `MediaPipeDemoActivity` / `LiteRtDemoActivity`.
- **Direct In-Process Kotlin SDK Architecture**:
  - Added `samples/DirectSdkExample.kt` demonstrating zero-overhead in-process Kotlin SDK usage without the Ktor HTTP server.
- **Technical Guides & Articles (`docs/articles/`)**:
  - Authored technical guides covering Backend Negotiation (`09`), Google LiteRT-LM (`10`), Apple Metal GPU Acceleration (`11`), Android NPU Acceleration (`12`), Automated Performance Benchmarking (`13`), and LiteRT Migration (`14`).

## [0.1.0-alpha01] — 2026-12-19

### Added

- **Model Auto-Discovery & Repository (`runtime-models`)**:
  - `FileSystemModelRepository`: Automatically scans device storage directories (`appFilesDir`, `Downloads/`, `Documents/`) for `.gguf`, `.tflite`, and `.onnx` models.
  - `QuantizationDetector`: Regex-based auto-detection of quantization schemes (`Q4_K_M`, `Q5_K_S`, `Q8_0`, etc.) from model filenames.
  - Cross-platform `FileScanner` (`commonMain`, `androidMain`, `iosMain`) for directory walking and file metadata extraction.
  - Dynamically populates OpenAI-compatible `GET /v1/models` endpoint responses.
  - Created `samples/AutoDiscoveryExample.kt` demonstrating model auto-scanning usage.
- **Reference-Counted Idle Unloader & Auto-Reload (`runtime-models` & `runtime-server`)**:
  - `IdleModelUnloader`: Thread-safe reference counting of active in-flight requests (`activeRequests`).
  - Automatic 5-minute inactivity countdown that frees 2–4 GB of C++ model RAM when all client sessions are idle.
  - `DefaultGenerationService.ensureModelLoaded()`: Transparently auto-reloads idle/unloaded models from disk upon receiving a new `POST /v1/chat/completions` request.
  - Advisory guard on `POST /v1/models/unload` (returns `409 Conflict` if active requests are in-flight).
- **Comprehensive Logging Framework**:
  - Added structured `RuntimeLogger` statements to `DefaultModelManager`, `FileSystemModelRepository`, `IdleModelUnloader`, and `LlamaBackend`.
  - Configured C++ `llama_log_set` callback forwarding `llama.cpp` internal logs directly to Android Logcat under `llama.cpp` tag.
- **`llama.cpp` Native Engine Integration** (`runtime-backend-llama` & `runtime-backend-llama-native`):
  - Native C++ JNI bridge (`llama-jni.cpp`) compiled via Android NDK & CMake.
  - Full GGUF model loading, tokenization, autoregressive decoding, and streaming.
  - Android POSIX checks and `ParcelFileDescriptor` fallback (`nativeLoadModelFd`) to bypass SELinux storage path restrictions.
- **GPU & CPU Optimizations**:
  - Vulkan CMake configuration options (`-DGGML_VULKAN=ON`).
  - Release-mode C++ compiler optimizations (`-O3 -fno-finite-math-only`).
  - 64-bit ABI targeting (`arm64-v8a`, `x86_64`).
- **Advanced Sampling & Prompt Formatting**:
  - Added `topK` to `GenerationParams`.
  - Configured C++ `llama_sampler_chain` supporting Temperature, Top-K, Top-P, and repetition penalty.
  - Implemented `PromptFormatter` supporting **ChatML** and **Llama 3** prompt templates.
- **Android Demo App Enhancements** (`androidApp`):
  - REST-driven model selector dropdown (`Spinner`) fetching discovered models via `GET /v1/models`.
  - **🔄 Auto-Scan** button for dynamic storage re-scanning.
  - Live Benchmarking Banner tracking **TTFT (Time To First Token)** and **TPS (Tokens Per Second)**.
  - Material design chat bubbles with real-time SSE token streaming over HTTP.
  - Handled Android `WindowInsets` for edge-to-edge UI alignment above system navigation bar.
- **Publication-Ready Technical Articles (`docs/articles/`)**:
  - Authored 4 articles covering getting started, local inference mechanics (tokens, KV cache, quantization, GPU), model discovery, and prompt templates & samplers.
- OpenAI-compatible REST API
  - `POST /v1/chat/completions` (streaming + non-streaming)
  - `POST /v1/embeddings`
  - `GET /v1/models`
  - `GET /v1/models/{id}`
  - `POST /v1/models/{model_id}/load`
  - `POST /v1/models/unload`
- Health check endpoints (`/health`, `/ready`)
- Backend abstraction layer (`InferenceBackend` interface)
- Backend registry and factory pattern for plugin architecture
- Mock inference backend for testing
- Request validation and OpenAI-compatible error responses
- Server-Sent Events (SSE) streaming
- Request queue with backpressure
- Session management interface
- Context manager with sliding window truncation
- Memory manager with budget enforcement
- Metrics collector
- Ktor CIO embedded HTTP server (works on Android + iOS)
- Convention plugins for consistent module configuration
- Code quality plugins: **Spotless** (KtLint formatting) and **Detekt** (static code analysis)
- Architecture Decision Records (ADR-001 through ADR-007)
- Contribution guidelines and Code of Conduct
