# Automatic Model Discovery, Binary Header Inspection & Quantization Detection

*How MobileGraph Runtime scans device storage, parses 4KB binary GGUF headers in 2 ms, auto-detects quantization schemes, and enforces safe single-active-model memory management.*

---

## Introduction

Managing model files on mobile operating systems presents unique software engineering challenges. Mobile devices have strict RAM limitations, and users download `.gguf` files to various directories (e.g. `Downloads`, `Documents`, or sandboxed app directories).

MobileGraph Runtime solves these challenges through **`FileSystemModelRepository`**, **`GgufHeaderParser`** (zero-RAM binary header inspector), **`QuantizationDetector`**, and **`IdleModelUnloader`**.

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

## 2. Quantization Format Auto-Detection (`QuantizationDetector`)

Quantization compresses 16-bit float weights (`FP16`) into 4-bit or 5-bit integers (`Q4_K_M`, `Q5_K_S`). 

When `FileSystemModelRepository` discovers a model file on disk, `QuantizationDetector` extracts the quantization scheme using regex pattern matching:

```kotlin
public object QuantizationDetector {
    private val quantRegex = Regex("(?i)Q[0-8]_[K0-9]_[A-Z0-9]+|IQ[1-4]_[A-Z0-9]+|Q[0-8]_[01]")

    fun detect(filename: String): String? {
        return quantRegex.find(filename)?.value?.uppercase()
    }
}
```

### Quantization Schemes Compared:
* **`Q4_K_M`**: Mobile Gold Standard! 4-bit weights (~0.95 GB RAM for 1.5B model).
* **`Q5_K_S`**: Higher precision 5-bit weights (~1.1 GB RAM).
* **`Q8_0`**: Near-FP16 8-bit precision (~1.8 GB RAM).

---

## 3. Zero-RAM Binary Header Detection (`GgufHeaderParser`)

Opening a multi-gigabyte `.gguf` file just to read model details (context window, parameter count, embedding dimensions) would waste hundreds of megabytes of RAM and take seconds to initialize.

**`GgufHeaderParser`** inspects the first **4 KB of a `.gguf` binary file** directly from disk in **2 milliseconds with 0 MB RAM overhead**:

```
┌────────────────────────────────────────────────────────┐
│ 1. Magic Header: "GGUF" (0x46554747 in Little Endian)  │
├────────────────────────────────────────────────────────┤
│ 2. Version: 2 or 3 (4 bytes)                           │
├────────────────────────────────────────────────────────┤
│ 3. Key-Value Metadata Pairs:                           │
│    • "general.architecture"   ──> "qwen2" / "llama"    │
│    • "llama.context_length"   ──> 4096 tokens          │
│    • "llama.embedding_length" ──> 1536 floats          │
│    • "general.parameter_count"──> 1,540,000,000 (~1.5B) │
└────────────────────────────────────────────────────────┘
```

### Benefits of Binary Header Detection:
1. **Magic Byte Validation**: Confirms `magic == 0x46554747` to immediately reject corrupt or non-GGUF files.
2. **Instant UI Metadata**: Populates `ModelDescriptor` with `contextLength` (4096), `embeddingLength` (1536), and `architecture` ("qwen2") for display in menus and API responses.
3. **Smart Engine Negotiation**: Feeds architecture metadata into `BackendNegotiator` to route the file to the optimal native backend.

---

## 4. Serving Models via OpenAI `GET /v1/models` Endpoint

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

## 5. Reference-Counted Idle Unloader (`IdleModelUnloader`)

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

---

## 6. Transparent Auto-Reloading on Demand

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

---

## 7. Sample Usage: Dynamic Model Loader UI in Android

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
        server.loadModel(selectedModelId) // Auto-negotiates optimal backend!
        statusText.text = "Ready: $selectedModelId"
    }
}
```
