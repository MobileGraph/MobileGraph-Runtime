# Roadmap

## Phase 1 — Foundation (Completed)

- [x] OpenAI-compatible API (`/v1/chat/completions`, `/v1/models`)
- [x] Chat completion (streaming + non-streaming)
- [x] Embedded HTTP server (Ktor CIO)
- [x] Backend abstraction (`InferenceBackend` interface)
- [x] Mock backend for testing
- [x] Request validation and error handling
- [x] Health check endpoints
- [x] llama.cpp backend (GGUF format)
- [x] Android demo app with real model

## Phase 2 — Core Features (Completed)

- [x] Embeddings endpoint (`/v1/embeddings`)
- [x] Download manager (model downloading from HuggingFace)
- [x] Session management (conversation continuity)
- [x] File system model repository (auto-discovery)
- [x] Model switching without restart
- [x] Memory monitoring and budget enforcement
- [x] Idle model unloading
- [x] KV cache reuse

## Phase 3 — Multiple Backends & Acceleration (Completed)

- [x] Google LiteRT-LM backend (LiteRT AI Edge)
- [x] GPU acceleration (Vulkan enabled / Metal MPS enabled)
- [x] Android Neural Networks API (NNAPI) support
- [x] Quantization format & binary header detection
- [x] Backend capability negotiation
- [x] Performance benchmarking suite

## Phase 4 — Advanced

- [ ] Gemini Nano backend
- [ ] ONNX Runtime GenAI backend
- [ ] Qualcomm AI Engine backend
- [ ] Multi-model support (model switching strategies)
- [ ] Maven Central publication
- [ ] Function calling support
- [ ] Vision model support (image inputs)

## Non-Goals

These are explicitly **not** in scope for MobileGraph Runtime:

- Agent framework → use MobileGraph SDK
- Prompt templates → use MobileGraph SDK
- RAG pipelines → use MobileGraph SDK
- MCP protocol → use MobileGraph SDK
- Cloud inference → use standard OpenAI/Gemini clients
- Model training or fine-tuning
- Workflow orchestration
