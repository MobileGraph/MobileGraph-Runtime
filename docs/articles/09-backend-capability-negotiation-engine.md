# Backend Capability Negotiation Engine: Intelligent Multi-Engine Routing

*How MobileGraph Runtime dynamically inspects model formats and requested capabilities to select the optimal native AI engine.*

---

## Concept

In a hybrid mobile AI runtime supporting multiple execution frameworks (`llama.cpp`, `Google AI Edge LiteRT-LM`, `ONNX Runtime`, `Mock`), requiring developers to hardcode backend engine names creates tight coupling and breaks when users load different model formats.

The **Backend Capability Negotiation Engine (`BackendNegotiator`)** acts as an intelligent router. It inspects a model's file format (`.gguf`, `.tflite`, `.onnx`), health status, and requested features (`CHAT_COMPLETION`, `EMBEDDING`, `STREAMING`, `GPU_ACCELERATION`) to score registered backends and select the optimal engine automatically.

---

## 🏗️ Architecture & Scoring Pipeline

```mermaid
flowchart TD
    Model[ModelDescriptor: .gguf / .tflite / .onnx] --> Negotiator[BackendNegotiator Engine]
    Req[Required Capabilities: STREAMING, GPU] --> Negotiator
    Negotiator --> Score[Compatibility Scoring Engine]
    
    Score -->|Format Match: +0.5| Llama[llama.cpp Engine: 0.8]
    Score -->|Format Match: +0.5| LiteRT[LiteRT-LM Engine: 0.0]
    Score -->|Format Match: +0.5| ONNX[ONNX Engine: 0.1]
    
    Llama --> Winner[Selected Engine: llama.cpp - 80% Confidence]
```

### Compatibility Scoring Matrix:
1. **Model Format Match (Weight: 50% / +0.5)**:
   * `.gguf` ──> Boosts `llama.cpp`.
   * `.tflite` / `.task` / `.bin` ──> Boosts `Google AI Edge LiteRT-LM`.
   * `.onnx` ──> Boosts `ONNX Runtime`.
2. **Capability Match (Weight: 30% / +0.1 per feature)**:
   * Matches requested features against backend `info.capabilities` (`STREAMING`, `EMBEDDING`, `GPU_ACCELERATION`).
3. **Health Check (Weight: 20% / +0.2)**:
   * Confirms backend health status (`backend.health().isHealthy`).

---

## 🚀 Usage Guide & API Code

### 1. Auto-Negotiation via Kotlin API

Call `server.loadModel(modelId)` without specifying a backend name:

```kotlin
// Server automatically inspects descriptor and selects "llama" or "litert"
server.loadModel("qwen2.5-1.5b-instruct-q4_k_m")
```

Logcat Output:
```
RuntimeServer: Negotiated backend 'llama' for model qwen2.5-1.5b-instruct-q4_k_m (Confidence: 80%, Reason: Matches GGUF model format for llama.cpp engine; Matched 2 of 2 required capabilities)
RuntimeServer: Model loaded: qwen2.5-1.5b-instruct-q4_k_m (backend: llama)
```

### 2. Manual Backend Override

If a developer wishes to force a specific engine, manual overrides remain fully supported:

```kotlin
// Force specific backend override
server.loadModel("qwen2.5-1.5b-instruct-q4_k_m", "llama")
```

---

## 💡 Summary

`BackendNegotiator` decouples high-level OpenAI REST requests from low-level native execution frameworks, enabling seamless multi-engine model loading across GGUF, TFLite, and ONNX model ecosystems.
