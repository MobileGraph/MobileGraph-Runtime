package io.mobilegraph.runtime.samples

/**
 * Sample: Model Auto-Discovery via FileSystemModelRepository
 *
 * Demonstrates scanning directories for .gguf model files,
 * auto-detecting quantization types (e.g. Q4_K_M), and querying
 * discovered models via the OpenAI-compatible GET /v1/models endpoint.
 */

/*
 * Step 1: Configure search directories in RuntimeServer
 *
 * ```kotlin
 * val server = RuntimeServer(
 *     config = RuntimeConfig(host = "0.0.0.0", port = 8080)
 * ) {
 *     registerBackend("llama", LlamaBackendFactory())
 *     
 *     // Add directories to auto-scan for .gguf files
 *     addModelDirectory("/sdcard/Download")
 *     addModelDirectory("/sdcard/Documents")
 *     addModelDirectory(context.getExternalFilesDir(null)?.absolutePath ?: "")
 * }
 * 
 * server.start()
 * ```
 *
 * Step 2: Query discovered models via OpenAI-compatible GET /v1/models endpoint
 *
 * ```bash
 * curl http://localhost:8080/v1/models
 * ```
 *
 * Response JSON:
 * ```json
 * {
 *   "object": "list",
 *   "data": [
 *     {
 *       "id": "qwen2.5-1.5b-instruct-q4_k_m",
 *       "object": "model",
 *       "created": 1797176662,
 *       "owned_by": "mobilegraph"
 *     },
 *     {
 *       "id": "gemma-2-2b-it-q5_k_s",
 *       "object": "model",
 *       "created": 1797176662,
 *       "owned_by": "mobilegraph"
 *     }
 *   ]
 * }
 * ```
 *
 * Step 3: Load any discovered model by its auto-detected ID
 *
 * ```kotlin
 * // Load Qwen 2.5 1.5B by its discovered ID
 * server.loadModel("qwen2.5-1.5b-instruct-q4_k_m", "llama")
 * ```
 *
 * Step 4: Perform chat completion using the loaded model
 *
 * ```bash
 * curl http://localhost:8080/v1/chat/completions \
 *   -H "Content-Type: application/json" \
 *   -d '{
 *     "model": "qwen2.5-1.5b-instruct-q4_k_m",
 *     "messages": [{"role": "user", "content": "Hello!"}],
 *     "stream": true
 *   }'
 * ```
 */
