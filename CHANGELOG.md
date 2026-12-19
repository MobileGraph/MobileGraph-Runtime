# Changelog

All notable changes to MobileGraph Runtime will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.1.0-alpha01] — 2026-12-19

### Added

- **`llama.cpp` Backend Integration** (`runtime-backend-llama` & `runtime-backend-llama-native`):
  - Native C++ JNI bridge (`llama-jni.cpp`) compiled via Android NDK & CMake.
  - Full GGUF model loading, tokenization, decoding, and sampling.
  - Android POSIX checks and `ParcelFileDescriptor` fallback (`nativeLoadModelFd`) to bypass SELinux storage path restrictions.
  - Forwarded internal `llama.cpp` error logs to Android Logcat (`llama_log_set`).
- **GPU & CPU Optimization**:
  - Vulkan CMake configuration options (`-DGGML_VULKAN=ON`).
  - Added Release-mode C++ compiler optimizations (`-O3 -fno-finite-math-only`).
  - 64-bit ABI targeting (`arm64-v8a`, `x86_64`).
- **Advanced Sampling & Prompt Formatting**:
  - Added `topK` to `GenerationParams`.
  - Configured C++ `llama_sampler_chain` supporting Temperature, Top-K, Top-P, and repetition penalty.
  - Implemented `PromptFormatter` supporting **ChatML** and **Llama 3** prompt templates.
- **Android Demo App Enhancements** (`androidApp`):
  - Model auto-scanner discovering `.gguf` files in app files directory and Downloads folder.
  - Model selector dropdown (`Spinner`) and manual path loader.
  - Live Benchmarking Banner tracking **TTFT (Time To First Token)** and **TPS (Tokens Per Second)**.
  - Material design chat bubbles with real-time SSE token streaming over HTTP.
  - Handle Android `WindowInsets` for edge-to-edge UI alignment above system navigation bar.
- OpenAI-compatible REST API
  - `POST /v1/chat/completions` (streaming + non-streaming)
  - `POST /v1/embeddings`
  - `GET /v1/models`
  - `GET /v1/models/{id}`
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
- Professional documentation (README, ARCHITECTURE, DESIGN, ROADMAP)
- Architecture Decision Records (ADR-001 through ADR-007)
- Contribution guidelines and Code of Conduct
