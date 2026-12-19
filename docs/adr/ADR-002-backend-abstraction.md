# ADR-002: Backend Abstraction

## Status
Accepted

## Context
The mobile AI landscape has multiple inference engines (llama.cpp, MediaPipe, ONNX Runtime, ExecuTorch, Gemini Nano, MLX). The runtime must support multiple engines without coupling the API/business logic to any specific one.

## Decision
Define a single `InferenceBackend` interface with methods for `loadModel`, `unloadModel`, `generate`, `generateStream`, `embeddings`, `cancel`, and `health`. Use a `BackendRegistry` + `BackendFactory` pattern for runtime discovery and instantiation.

## Consequences
### Positive
- New backends added without modifying existing code (Open/Closed Principle)
- Backend can be swapped at runtime
- HTTP layer is completely decoupled from inference engines
- Testing is trivial with MockInferenceBackend

### Negative
- Lowest common denominator API — advanced backend-specific features need the `extras` map
- Extra indirection compared to direct backend usage

## Alternatives Considered
1. **Direct integration** — Simpler but tightly coupled; adding a new backend requires modifying existing code
2. **Separate process per backend** — Maximum isolation but high IPC overhead on mobile
3. **Plugin loading via reflection** — More dynamic but fragile on mobile platforms (especially iOS)
