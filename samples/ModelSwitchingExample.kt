package io.mobilegraph.runtime.samples

/**
 * Sample: Model Switching
 *
 * Demonstrates switching between models at runtime without restarting the server.
 * MobileGraph Runtime enforces a single active model to prevent device OOM.
 */

/*
 * Step 1: Start runtime with multiple backends and model directories
 *
 * ```kotlin
 * val server = RuntimeServer(
 *     config = RuntimeConfig(host = "0.0.0.0", port = 8080)
 * ) {
 *     registerBackend("mock", MockBackendFactory())
 *     registerBackend("llama.cpp", LlamaCppBackendFactory())
 *     addModelDirectory("/data/local/tmp/models")
 * }
 * server.start()
 * ```
 *
 * Step 2: Load the first model (e.g., Llama 3 8B)
 *
 * ```kotlin
 * server.loadModel("llama-3-8b-instruct", "llama.cpp")
 * ```
 *
 * Step 3: Perform inference with the first model
 *
 * ```bash
 * curl -X POST http://localhost:8080/v1/chat/completions \
 *   -H "Content-Type: application/json" \
 *   -d '{
 *     "model": "llama-3-8b-instruct",
 *     "messages": [{"role": "user", "content": "Summarize this document"}]
 *   }'
 * ```
 *
 * Step 4: Switch to a different model (e.g., Mistral 7B)
 * Previous model is automatically unloaded to free device memory.
 *
 * ```kotlin
 * server.loadModel("mistral-7b-instruct", "llama.cpp")
 * ```
 *
 * Step 5: Query the active model
 *
 * ```bash
 * curl http://localhost:8080/health
 * # Response shows: "activeModel": "mistral-7b-instruct"
 * ```
 */
