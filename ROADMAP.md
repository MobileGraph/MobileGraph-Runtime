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

## Phase 3 — Multiple Backends

- [ ] MediaPipe LLM Inference backend
- [x] GPU acceleration (Vulkan enabled / Metal WIP)
- [ ] Android Neural Networks API (NNAPI) support
- [ ] Quantization format detection
- [ ] Backend capability negotiation
- [ ] Performance benchmarking suite

## Phase 4 — Advanced

- [ ] Gemini Nano backend
- [ ] ONNX Runtime GenAI backend
- [ ] ExecuTorch backend
- [ ] MLX backend (Apple Silicon)
- [ ] Qualcomm AI Engine backend
- [ ] Multi-model support (model switching strategies)
- [ ] iOS sample application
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
