# Seamless Model Switching & Memory Budget Guard on Mobile Hardware

*How MobileGraph Runtime switches LLM models dynamically without restarting the server while enforcing RAM budgets to prevent Out-Of-Memory (OOM) crashes.*

---

## Introduction

On desktop and server environments with 24GB+ VRAM, hosting multiple Large Language Models simultaneously is common practice. On mobile devices with 4GB to 8GB of shared RAM, loading two 2B+ parameter models into memory at the same time will cause the mobile OS Out-Of-Memory daemon (`lmkd`) to forcefully kill the app process.

To provide a robust developer experience, MobileGraph Runtime implements **Seamless Model Switching** and **Pre-Allocation Memory Budget Enforcement** (`DefaultMemoryManager`).

---

## 🏗️ Architecture & Model Transition State Machine

MobileGraph Runtime enforces a **Single Active Model** pattern using a thread-safe state machine (`DefaultModelManager`).

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Loading: loadModel("qwen-1.5b")
    Loading --> Ready: Model Active in C++ RAM
    Ready --> Unloading: loadModel("bge-small")
    Note over Unloading: Frees previous model weights & KV Cache
    Unloading --> Loading: Load new model file
    Loading --> Ready: New Model Active
    Ready --> Error: Insufficient RAM / Bad File
    Error --> Idle: Reset
```

### Transition Steps During Model Switching:
1. **Request Received**: Client calls `POST /v1/models/bge-small/load` or sends an inference request for `bge-small`.
2. **Pre-Check Memory**: `DefaultMemoryManager.wouldExceedBudget(modelSize)` verifies if sufficient RAM is available.
3. **Safely Unload Active Model**: `onUnloadModel` frees previous C++ model weights (`llama_model_free`) and attention KV cache (`llama_free`).
4. **Allocate New Model**: Native C++ engine loads `bge-small` from storage into memory.
5. **State Updated**: `modelState` transitions to `ModelState.Ready`.

---

## 🛡️ Pre-Allocation Memory Budget Guard (`MemoryManager`)

Instead of attempting a native C++ allocation that might crash the application with a SIGKILL when system RAM is low, MobileGraph Runtime checks memory budget bounds **before** native allocation:

```kotlin
val modelSize = ByteSize(descriptor.sizeBytes)

if (descriptor.sizeBytes > 0 && memoryManager.wouldExceedBudget(modelSize)) {
    logger.e("RuntimeServer") { 
        "Cannot load model ${descriptor.id}: size (${descriptor.displaySize}) exceeds memory budget (${memoryManager.memoryBudget()})" 
    }
    return RuntimeResult.failure(
        RuntimeException.InsufficientMemory(
            requiredBytes = descriptor.sizeBytes,
            availableBytes = memoryManager.availableMemory().bytes,
        )
    )
}
```

### OpenAI Error Mapping (`507 Insufficient Storage`):
When a model exceeds the memory budget, the REST API returns a clean, structured JSON error response:

```json
{
  "error": {
    "message": "Insufficient memory: required=2.5 GB, available=1.1 GB",
    "type": "insufficient_memory_error",
    "code": "insufficient_memory"
  }
}
```

This allows the mobile app UI to display a friendly warning dialog (e.g. *"Please close background apps before loading this 2.5 GB model"*) instead of suffering a process crash!

---

## 🚀 Usage Guide: Dynamic Model Switching

### 1. Load First Model (e.g., Qwen 2.5 1.5B Chat)

```bash
curl -X POST http://localhost:8080/v1/models/qwen2.5-1.5b-instruct-q4_k_m/load
```

**Response**:
```json
{
  "id": "qwen2.5-1.5b-instruct-q4_k_m",
  "created": 1797176662,
  "owned_by": "mobilegraph-runtime"
}
```

### 2. Switch to Embedding Model (e.g., BGE-Small)

Calling `load` on `bge-small-en-v1.5` automatically unloads `qwen2.5-1.5b` from C++ RAM first:

```bash
curl -X POST http://localhost:8080/v1/models/bge-small-en-v1.5/load
```

### 3. Check Active Model Status (`GET /health`)

```bash
curl http://localhost:8080/health
```

**Response**:
```json
{
  "status": "UP",
  "uptimeMs": 45120,
  "activeModel": "bge-small-en-v1.5",
  "activeSessions": 1,
  "queuedRequests": 0
}
```

---

## 📱 Android Code Example

```kotlin
fun switchModel(newModelId: String) {
    scope.launch(Dispatchers.IO) {
        try {
            // Unloads active model & loads new model dynamically
            server.loadModel(newModelId, "llama")
            
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Switched to $newModelId!", Toast.LENGTH_SHORT).show()
            }
        } catch (e: RuntimeException.InsufficientMemory) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "⚠️ Insufficient RAM to load $newModelId", Toast.LENGTH_LONG).show()
            }
        }
    }
}
```

---

## 💡 Summary

By enforcing a **Single Active Model State Machine** and **Pre-Allocation Memory Budget Guards**, MobileGraph Runtime delivers zero-downtime model switching while protecting mobile applications from memory crashes.
