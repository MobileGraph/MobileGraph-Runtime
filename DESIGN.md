# Design Decisions

This document explains the key architectural and design decisions in MobileGraph Runtime.

## 1. OpenAI-Compatible API

**Decision:** Expose all inference capabilities through the OpenAI REST API specification.

**Rationale:**
- OpenAI's API is the de facto standard for LLM interaction
- Every major AI framework, SDK, and tool already supports it
- Applications can switch between cloud and local inference with zero code changes
- Reduces adoption friction — developers already know the API

**Trade-offs:**
- Some OpenAI features (function calling, fine-tuning) are not applicable locally
- We return 501/400 for unsupported features rather than silently ignoring them

## 2. Backend Abstraction (Plugin Architecture)

**Decision:** Define a single `InferenceBackend` interface that all inference engines implement.

**Rationale:**
- The mobile AI landscape is fragmented (llama.cpp, MediaPipe, ONNX, ExecuTorch, MLX)
- New inference engines appear frequently
- The HTTP/API layer should never know which engine is running
- Backends can be swapped at runtime without restarting

**Pattern:** Registry + Factory
- `BackendFactory` creates instances
- `BackendRegistry` discovers and manages factories
- New backends are added via `registry.register("name", factory)` — no code modification needed

## 3. Kotlin Multiplatform

**Decision:** Build the entire runtime in Kotlin Multiplatform targeting Android and iOS.

**Rationale:**
- Single codebase for business logic, domain models, and service layer
- Platform-specific code only where needed (logging, UUID, file I/O)
- Kotlin coroutines and Flow are ideal for streaming inference
- Ktor Server CIO engine runs on both JVM/Android and Kotlin/Native (iOS)

**expect/actual usage:**
- `platformLogger()` — Logcat on Android, NSLog on iOS
- `generateUUID()` — java.util.UUID on Android, NSUUID on iOS

## 4. Clean Architecture with Strict Layering

**Decision:** Strict module boundaries with dependency inversion.

**Rationale:**
- Inner modules (domain, common) never depend on outer modules (server, HTTP)
- Makes the codebase testable — services can be unit-tested without HTTP
- Enables future use cases (embedding the runtime without HTTP, SDK integration)

**Composition Root:** `runtime-server` is the only module that knows about all others. It wires dependencies manually (no DI framework) to minimize dependencies.

## 5. Embedded HTTP Server (Ktor CIO)

**Decision:** Use Ktor Server with the CIO engine as the embedded HTTP server.

**Rationale:**
- CIO is the only Ktor engine that supports Kotlin/Native (iOS)
- Lightweight, coroutine-based, no external dependencies
- Content negotiation, CORS, and routing are first-class features
- Well-maintained by JetBrains

**Alternative considered:** NanoHTTPD — rejected because it's Java-only and doesn't support coroutines.

## 6. Single Active Model

**Decision:** Only one model may be loaded at a time.

**Rationale:**
- Mobile devices have limited RAM (typically 4-8 GB total)
- LLMs consume 2-8 GB of memory
- Multiple concurrent models would exhaust device memory
- Simplifies memory management and backend lifecycle

**Future:** Multi-model support can be added later with a model-switching strategy that unloads the idle model.

## 7. Lazy Model Loading

**Decision:** Models are loaded on-demand, not at startup.

**Rationale:**
- Model loading takes 2-30 seconds depending on size
- The server should start instantly and be ready for health checks
- Applications control when to load models based on user intent
- Idle unloading (future) reclaims memory when the model is not in use

## 8. Server-Sent Events for Streaming

**Decision:** Use SSE (not WebSockets) for streaming chat completions.

**Rationale:**
- Matches the OpenAI streaming specification exactly
- SSE is simpler than WebSockets (unidirectional)
- Works over standard HTTP (no protocol upgrade needed)
- Better compatibility with proxies and load balancers

## 9. Manual Dependency Injection

**Decision:** Wire dependencies manually in `RuntimeServer` rather than using a DI framework.

**Rationale:**
- Minimizes external dependencies (no Koin, Hilt, etc.)
- The dependency graph is small enough to manage manually
- Compile-time safety — no runtime reflection
- Better KMP compatibility (DI frameworks often have platform-specific issues)

## 10. Sealed Exception Hierarchy

**Decision:** All runtime errors extend `RuntimeException` as a sealed class.

**Rationale:**
- Exhaustive `when` matching in Kotlin — the compiler catches missing cases
- Clean mapping from exceptions to HTTP status codes in `ErrorMapper`
- No stringly-typed error codes or generic `Exception` types
- Each error type carries domain-specific context (e.g., `ModelNotFound.modelId`)

## Performance Considerations

### Memory
- `ByteSize` value class — zero-overhead memory tracking
- Memory budget enforcement before model loading
- Future: idle model unloading after timeout

### Throughput
- Coroutine-based request queue with semaphore backpressure
- Streaming avoids buffering entire responses in memory
- Ktor CIO uses non-blocking I/O

### Latency
- Lazy model loading avoids startup delay
- KV cache reuse (backend-dependent) reduces prompt re-processing
- Direct backend invocation — no inter-process communication
