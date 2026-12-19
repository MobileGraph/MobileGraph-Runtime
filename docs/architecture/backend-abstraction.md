# Backend Abstraction Layer

## Plugin & Registry Design

The inference layer in MobileGraph Runtime is fully pluggable and backend-agnostic. No HTTP, validation, or business logic code couples to any specific inference engine.

```mermaid
classDiagram
    class InferenceBackend {
        <<interface>>
        +info: BackendInfo
        +loadModel(path: String, config: BackendConfig)
        +unloadModel()
        +isModelLoaded(): Boolean
        +generate(messages, params): GenerationResult
        +generateStream(messages, params): Flow~GenerationToken~
        +embeddings(texts): List~FloatArray~
        +cancel()
        +health(): BackendHealth
    }

    class BackendRegistry {
        -backends: Map~String, BackendFactory~
        +register(name: String, factory: BackendFactory)
        +create(name: String): InferenceBackend
        +availableBackends(): Set~String~
        +hasBackend(name: String): Boolean
        +unregister(name: String)
    }

    class BackendFactory {
        <<interface>>
        +create(): InferenceBackend
    }

    class MockInferenceBackend {
        +tokenDelayMs: Long
        +defaultResponse: String
    }

    class LlamaCppBackend {
        <<future>>
    }

    class MediaPipeBackend {
        <<future>>
    }

    class ExecuTorchBackend {
        <<future>>
    }

    InferenceBackend <|.. MockInferenceBackend
    InferenceBackend <|.. LlamaCppBackend
    InferenceBackend <|.. MediaPipeBackend
    InferenceBackend <|.. ExecuTorchBackend

    BackendFactory --> InferenceBackend : produces
    BackendRegistry --> BackendFactory : manages
```

## Adding a Custom Backend in 3 Steps

1. **Implement `InferenceBackend`**:
   ```kotlin
   class MyCustomBackend : InferenceBackend { ... }
   ```

2. **Implement `BackendFactory`**:
   ```kotlin
   class MyCustomBackendFactory : BackendFactory {
       override fun create(): InferenceBackend = MyCustomBackend()
   }
   ```

3. **Register at Server Startup**:
   ```kotlin
   val server = RuntimeServer(config) {
       registerBackend("my-custom", MyCustomBackendFactory())
   }
   ```
