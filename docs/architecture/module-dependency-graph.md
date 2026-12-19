# Module Dependency Graph

## Architecture Layers & Dependencies

MobileGraph Runtime follows Clean Architecture with strict dependency inversion.

```mermaid
graph TD
    SERVER["runtime-server<br/>(Embedded Ktor CIO Server & Composition Root)"]
    API["runtime-api<br/>(OpenAI Schema, Request Validation, Error Mapping)"]
    CORE["runtime-core<br/>(Domain Models, Service Interfaces, Runtime Config)"]
    BACKENDS["runtime-backends<br/>(InferenceBackend Interface, Registry, Factory)"]
    MODELS["runtime-models<br/>(ModelManager, ModelRepository, Format Detectors)"]
    COMMON["runtime-common<br/>(Result, Exceptions, Logger, ByteSize, Clock)"]
    MOCK["runtime-backend-mock<br/>(MockInferenceBackend for Tests)"]
    APP["androidApp<br/>(Demo Launcher Activity)"]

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
    MOCK --> CORE
    MOCK --> COMMON

    APP --> SERVER
    APP --> MOCK
```

## Layer Definitions

| Module | Scope | Allowed Dependencies |
| :--- | :--- | :--- |
| `runtime-common` | Foundational utilities, error hierarchy, logging, clock, byte size | None (Leaf) |
| `runtime-core` | Business domain models, configuration, service interfaces | `runtime-common` |
| `runtime-backends` | Backend plugin abstractions (`InferenceBackend`), registry, capabilities | `runtime-common`, `runtime-core` |
| `runtime-models` | Model discovery, lifecycle state machine, descriptor metadata | `runtime-common`, `runtime-core` |
| `runtime-api` | OpenAI API validation, HTTP status mapping, SSE formatter | `runtime-common`, `runtime-core` |
| `runtime-server` | Embedded Ktor CIO HTTP server, route handlers, composition root | All modules |
| `runtime-backend-mock` | Canned response backend for testing & CI without GPU weights | `runtime-backends`, `runtime-core`, `runtime-common` |
| `androidApp` | Headless launcher demo application | `runtime-server`, `runtime-backend-mock` |
