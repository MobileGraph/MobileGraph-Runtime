# Google AI Edge LiteRT-LM Backend: Native Model Execution & Hardware Delegation

*How MobileGraph Runtime executes Google Gemma, Phi, and LiteRT model tasks locally on mobile CPUs, GPUs, and NPUs using com.google.ai.edge.litertlm.*

---

## Concept

**Google AI Edge LiteRT-LM** (*Lite Runtime for Language Models*, formerly TensorFlow Lite) is Google's official native engine for running quantized Large Language Models (such as `Gemma 2B`, `Gemma 7B`, `Phi-3-Mini`, `Falcon 1B`) exported to `.bin` / `.task` / `.tflite` format.

By integrating `:runtime-backends:runtime-backend-litert`, MobileGraph Runtime provides native support for Google's LiteRT ecosystem, offering hardware delegation across **CPU**, **GPU**, and **NPU** accelerators.

---

## 🏗️ Architecture & Engine Lifecycle

```mermaid
sequenceDiagram
    participant App as Mobile App / Ktor Server
    participant Backend as LiteRtBackend
    participant Wrapper as LiteRtWrapper
    participant Engine as com.google.ai.edge.litertlm.Engine
    participant Conversation as com.google.ai.edge.litertlm.Conversation

    App->>Backend: loadModel("/path/to/gemma-2b.bin", config)
    Backend->>Wrapper: resolveBackend(config) -> Backend.GPU() / Backend.NPU()
    Wrapper->>Engine: Engine(EngineConfig(modelPath, backend, maxNumTokens))
    Engine->>Engine: initialize()
    Engine-->>Backend: Engine Initialized on Acceleration Hardware

    App->>Backend: generateStream(messages, params)
    Wrapper->>Engine: createConversation(ConversationConfig)
    Engine-->>Conversation: Conversation Active
    Wrapper->>Conversation: sendMessageStream(promptText)
    loop Token Streaming
        Conversation-->>Wrapper: messageChunk
        Wrapper-->>App: Emit GenerationToken(text)
    end
    Wrapper->>Conversation: close()
```

---

## ⚙️ Hardware Delegation Resolution (`Backend`)

`LiteRtWrapper` dynamically inspects `BackendConfig` and routes model operations to the selected hardware acceleration delegate:

```kotlin
private fun resolveBackend(config: BackendConfig): Backend = when {
    config.useNpu -> {
        accelerationName = "NPU"
        val nativeLibDir = config.extras["npuNativeLibraryDir"]
        if (!nativeLibDir.isNullOrBlank()) {
            Backend.NPU(nativeLibraryDir = nativeLibDir)
        } else {
            Backend.NPU()
        }
    }
    config.useGpu -> {
        accelerationName = "GPU"
        Backend.GPU()
    }
    else -> {
        accelerationName = "CPU"
        Backend.CPU(threadCount = config.threadCount.takeIf { it > 0 })
    }
}
```

---

## 🚀 Usage Guide & API Code

### 1. Registering LiteRT-LM Backend in RuntimeServer

```kotlin
val server = RuntimeServer(config) {
    registerBackend("litert", LiteRtBackendFactory())
    addModelDirectory("/sdcard/Download")
}

// Load a LiteRT Gemma model
server.loadModel("gemma-2b-it-gpu")
```

### 2. Executing Streaming Chat Completion (`POST /v1/chat/completions`)

```bash
curl http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gemma-2b-it-gpu",
    "messages": [
      {"role": "user", "content": "Explain quantum computing in 2 sentences."}
    ],
    "stream": true,
    "temperature": 0.7
  }'
```

---

## 💡 Summary

`:runtime-backends:runtime-backend-litert` integrates Google's official `com.google.ai.edge.litertlm` API into MobileGraph Runtime, delivering thread-safe streaming, conversation management, and hardware delegation across CPUs, GPUs, and NPUs.
