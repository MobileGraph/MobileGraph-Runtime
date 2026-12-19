# Automatic Model Discovery, Intelligent Idle Unloading & Dynamic Model Switching on Mobile Devices

*How MobileGraph Runtime scans device storage, auto-detects GGUF metadata, prevents multi-app conflicts via reference counting, and auto-reloads idle models on demand.*

---

## Introduction

Managing model files on mobile operating systems presents unique software engineering challenges. Mobile devices have strict RAM limitations, and users download `.gguf` files to various directories (e.g. `Downloads`, `Documents`, or sandboxed app directories).

In a multi-client mobile runtime where multiple apps might call the local HTTP server, two critical risks exist:
1. **Uncoordinated Unloads**: One app calling `POST /v1/models/unload` while another app is actively streaming a response.
2. **RAM Bloat**: Leaving a 3GB model in memory indefinitely after the user stops using the AI.

MobileGraph Runtime solves these challenges through **`FileSystemModelRepository`**, **`IdleModelUnloader`**, and **Transparent Auto-Reloading**.

---

## 1. Automatic Storage Scanning (`FileSystemModelRepository`)

Instead of requiring developers to hardcode model file paths, `FileSystemModelRepository` recursively scans designated storage directories for recognized model files (`.gguf`, `.tflite`, `.onnx`).

```
Mobile Storage
  ├── /Android/data/app/files/ ──> gemma-2-2b-it.q4_k_m.gguf
  ├── /sdcard/Download/ ─────────> qwen2.5-1.5b-instruct-q5_k_s.gguf
  └── /sdcard/Documents/ ────────> llama-3.2-1b-q8_0.gguf
```

### Registration in Server Setup:

```kotlin
val server = RuntimeServer(config) {
    registerBackend("llama", LlamaBackendFactory())

    // Configure storage directories for auto-discovery
    addModelDirectory("/sdcard/Download")
    addModelDirectory("/sdcard/Documents")
    addModelDirectory(context.getExternalFilesDir(null)?.absolutePath ?: "")
}
```

---

## 2. Quantization Type Auto-Detection (`QuantizationDetector`)

When `FileSystemModelRepository` discovers a model file on disk, it extracts the quantization scheme automatically using regex pattern matching:

```kotlin
public object QuantizationDetector {
    private val quantRegex = Regex("(?i)Q[0-8]_[K0-9]_[A-Z0-9]+|IQ[1-4]_[A-Z0-9]+|Q[0-8]_[01]")

    fun detect(filename: String): String? {
        return quantRegex.find(filename)?.value?.uppercase()
    }
}
```

### Detection Examples:
* `qwen2.5-1.5b-instruct-q4_k_m.gguf` ──> **`Q4_K_M`**
* `gemma-2-2b-it-q5_k_s.gguf` ─────────────> **`Q5_K_S`**
* `llama-3.2-1b-q8_0.gguf` ──────────────> **`Q8_0`**

---

## 3. Serving Models via OpenAI `GET /v1/models` Endpoint

When a client queries the `GET /v1/models` endpoint, `ModelService` queries `FileSystemModelRepository.discoverModels()`, returning standard OpenAI JSON responses:

```bash
curl http://localhost:8080/v1/models
```

```json
{
  "object": "list",
  "data": [
    {
      "id": "qwen2.5-1.5b-instruct-q4_k_m",
      "object": "model",
      "created": 1797176662,
      "owned_by": "mobilegraph"
    },
    {
      "id": "gemma-2-2b-it-q5_k_s",
      "object": "model",
      "created": 1797176662,
      "owned_by": "mobilegraph"
    }
  ]
}
```

---

## 4. Reference-Counted Idle Unloader (`IdleModelUnloader`)

To prevent multi-app conflicts, `IdleModelUnloader` tracks active in-flight requests and manages a background inactivity countdown:

```mermaid
stateDiagram-v2
    [*] --> ModelLoaded
    ModelLoaded --> ActiveRequests: Request Started (count++)
    ActiveRequests --> ActiveRequests: Concurrent Request (count++)
    ActiveRequests --> CheckingCount: Request Finished (count--)
    CheckingCount --> ActiveRequests: Count > 0 (Other app still active)
    CheckingCount --> CountdownStarted: Count == 0 (No active users)
    CountdownStarted --> ActiveRequests: New Request Arrives (Cancels Countdown)
    CountdownStarted --> AutoUnloaded: Idle Timeout Elapses (e.g. 5 min)
    AutoUnloaded --> RAMFreed: 100% C++ Memory Reclaimed
```

### How Reference Counting Works:
1. **`onRequestStarted()`**: Increments reference count (`activeRequests++`) and cancels any pending idle timer.
2. **`onRequestFinished()`**: Decrements count (`activeRequests--`). When count hits **0**, starts a 5-minute countdown.
3. **Auto-Reclamation**: If 5 minutes pass with zero requests, `modelManager.unloadModel()` frees 2–4 GB of C++ RAM back to the mobile OS.
4. **Advisory REST Guard**: Calling `POST /v1/models/unload` when `activeRequests > 0` returns `409 Conflict`, preventing App A from terminating App B's active inference session.

---

## 5. Transparent Auto-Reloading on Demand

When an app sends a request *after* a model has been idle-unloaded, the runtime automatically reloads the model from disk without returning an error to the client:

```mermaid
sequenceDiagram
    participant Client as Client App B
    participant Service as DefaultGenerationService
    participant Repo as FileSystemModelRepository
    participant Backend as LlamaBackend (C++)

    Note over Backend: Model was auto-unloaded 10 min ago (RAM Freed)
    Client->>Service: POST /v1/chat/completions ("qwen2.5-1.5b")
    Service->>Service: Check activeBackend.isModelLoaded() -> FALSE
    Note over Service: Triggers Transparent Auto-Reload!
    Service->>Repo: findModel("qwen2.5-1.5b")
    Repo-->>Service: ModelDescriptor(path = "/sdcard/Download/qwen2.5...")
    Service->>Backend: loadModel(descriptor) (~1.2s file load)
    Backend-->>Service: Model Ready in C++ RAM
    Service->>Backend: generateStream(prompt)
    Backend-->>Client: Stream tokens via SSE in real-time!
```

### Client Benefits:
* **Zero Client Boilerplate**: Client apps simply call `POST /v1/chat/completions` without pre-checking load state.
* **Seamless Streaming**: The HTTP connection remains open during the ~1.2-second reload phase, followed immediately by real-time token streaming.

---

## 6. Sample Usage: Dynamic Model Loader UI in Android

```kotlin
// 1. Fetch available models from GET /v1/models
val models = withContext(Dispatchers.IO) { queryModelsEndpoint() }

// 2. Populate Spinner dropdown
modelSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, models)

// 3. Load selected model on user tap
loadButton.setOnClickListener {
    val selectedModelId = modelSpinner.selectedItem.toString()
    
    scope.launch {
        statusText.text = "Loading $selectedModelId into memory..."
        server.loadModel(selectedModelId, "llama")
        statusText.text = "Ready: $selectedModelId"
    }
}
```
