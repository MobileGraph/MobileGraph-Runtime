# Architecture

## Overview

MobileGraph Runtime follows **Clean Architecture** principles with a strict dependency rule: inner modules never depend on outer modules.

## Module Dependency Graph

```mermaid
graph TD
    SERVER["runtime-server<br/>(Composition Root)"]
    API["runtime-api<br/>(OpenAI Mapping)"]
    CORE["runtime-core<br/>(Domain + Services)"]
    BACKENDS["runtime-backends<br/>(Abstraction)"]
    MODELS["runtime-models<br/>(Model Management)"]
    COMMON["runtime-common<br/>(Utilities)"]
    MOCK["runtime-backend-mock<br/>(Test Backend)"]
    LLAMA["runtime-backend-llama<br/>(Llama KMP Wrapper)"]
    LLAMA_NATIVE["runtime-backend-llama-native<br/>(C++ JNI / CMake / llama.cpp)"]
    APP["androidApp<br/>(Demo & Benchmark)"]

    SERVER --> API
    SERVER --> CORE
    SERVER --> BACKENDS
    SERVER --> MODELS
    SERVER --> COMMON

    API --> CORE
    API --> COMMON

    CORE --> COMMON

    BACKENDS --> CORE
    BACKENDS --> COMMON

    MODELS --> CORE
    MODELS --> COMMON

    MOCK --> BACKENDS
    LLAMA --> BACKENDS
    LLAMA --> LLAMA_NATIVE

    APP --> SERVER
    APP --> MOCK
    APP --> LLAMA
```

## Layers

### Layer 1: `runtime-common` (Foundation)

Zero domain logic. Contains:
- Sealed exception hierarchy (`RuntimeException`)
- Result type (`RuntimeResult<T>`)
- Logging abstraction (`RuntimeLogger`)
- Clock abstraction (`RuntimeClock`)
- UUID generation (`expect`/`actual`)
- Memory size utilities (`ByteSize`)

**Dependency rule:** Depends on nothing (leaf module).

### Layer 2: `runtime-core` (Domain)

Domain models and service interfaces. Contains:
- OpenAI-compatible request/response models
- Service interfaces (`GenerationService`, `ModelService`, etc.)
- No implementations — only contracts

**Dependency rule:** Depends only on `runtime-common`.

### Layer 3: `runtime-backends` + `runtime-models` (Infrastructure Abstractions)

- `runtime-backends`: The `InferenceBackend` interface, registry, and factory pattern
- `runtime-backend-mock`: Mock backend implementation for unit testing
- `runtime-backend-llama`: KMP wrapper for llama.cpp, prompt formatters, native bindings
- `runtime-backend-llama-native`: C++ JNI bridge, CMake build, Vulkan flags, and llama.cpp submodule
- `runtime-models`: Model management interfaces (`ModelManager`, `ModelRepository`)

**Dependency rule:** Depend on `runtime-common` and `runtime-core`.

### Layer 4: `runtime-api` (API Mapping)

Translates between domain types and OpenAI API format:
- Request validation
- Error mapping (exceptions → HTTP status codes)
- SSE formatting for streaming

**Dependency rule:** Depends on `runtime-common` and `runtime-core`. No HTTP framework dependency.

### Layer 5: `runtime-server` (Composition Root)

The outermost layer that wires everything together:
- Ktor HTTP server with CIO engine
- Route handlers
- Service implementation wiring
- Dependency injection (manual)

**Dependency rule:** Depends on all other modules. This is the only module that knows about Ktor.

## Request Lifecycle

```mermaid
sequenceDiagram
    participant Client
    participant Ktor as Ktor Server
    participant Routes as Route Handler
    participant Validator as RequestValidator
    participant Queue as RequestQueue
    participant Service as GenerationService
    participant Backend as InferenceBackend
    participant Model as Local Model

    Client->>Ktor: POST /v1/chat/completions
    Ktor->>Routes: Deserialize request
    Routes->>Validator: Validate request
    Validator-->>Routes: OK
    Routes->>Queue: Enqueue request
    Queue-->>Routes: Slot acquired
    Routes->>Service: complete(request)
    Service->>Backend: generate(messages, params)
    Backend->>Model: Run inference
    Model-->>Backend: Generated tokens
    Backend-->>Service: GenerationResult
    Service-->>Routes: ChatCompletionResponse
    Routes->>Queue: Release slot
    Routes-->>Ktor: HTTP 200 + JSON
    Ktor-->>Client: Response
```

## Backend Abstraction

```mermaid
classDiagram
    class InferenceBackend {
        <<interface>>
        +info: BackendInfo
        +loadModel(path, config)
        +unloadModel()
        +generate(messages, params) GenerationResult
        +generateStream(messages, params) Flow~GenerationToken~
        +embeddings(texts) List~FloatArray~
        +cancel()
        +health() BackendHealth
    }

    class BackendRegistry {
        +register(name, factory)
        +create(name) InferenceBackend
        +availableBackends() Set~String~
    }

    class BackendFactory {
        <<interface>>
        +create() InferenceBackend
    }

    class MockInferenceBackend {
        +tokenDelayMs: Long
        +defaultResponse: String
    }

    InferenceBackend <|.. MockInferenceBackend
    BackendFactory --> InferenceBackend : creates
    BackendRegistry --> BackendFactory : stores
```

## Design Principles

1. **Dependency Inversion** — All modules depend on abstractions (interfaces), not implementations
2. **Single Responsibility** — Each module has one clear purpose
3. **Open/Closed** — New backends plug in without modifying existing code
4. **Composition over Inheritance** — Services are composed via constructor injection
5. **Mobile-First** — Memory budgets, lazy loading, idle unloading designed for constrained devices
