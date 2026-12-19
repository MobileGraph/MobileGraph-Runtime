package io.mobilegraph.runtime.samples

/**
 * Sample: Simple Chat Completion
 *
 * Demonstrates how to start MobileGraph Runtime and make a
 * basic chat completion request using curl or any HTTP client.
 */

/*
 * Step 1: Start the runtime in your Android app
 *
 * ```kotlin
 * val server = RuntimeServer(
 *     config = RuntimeConfig(host = "0.0.0.0", port = 8080)
 * ) {
 *     registerBackend("mock", MockBackendFactory())
 * }
 * server.start()
 * server.loadModel("my-model", "mock")
 * ```
 *
 * Step 2: Send a chat completion request
 *
 * ```bash
 * curl -X POST http://localhost:8080/v1/chat/completions \
 *   -H "Content-Type: application/json" \
 *   -d '{
 *     "model": "my-model",
 *     "messages": [
 *       {"role": "system", "content": "You are a helpful assistant."},
 *       {"role": "user", "content": "What is Kotlin Multiplatform?"}
 *     ],
 *     "temperature": 0.7,
 *     "max_tokens": 256
 *   }'
 * ```
 *
 * Expected response:
 * ```json
 * {
 *   "id": "chatcmpl-abc123",
 *   "object": "chat.completion",
 *   "created": 1234567890,
 *   "model": "my-model",
 *   "choices": [{
 *     "index": 0,
 *     "message": {
 *       "role": "assistant",
 *       "content": "Kotlin Multiplatform is..."
 *     },
 *     "finish_reason": "stop"
 *   }],
 *   "usage": {
 *     "prompt_tokens": 25,
 *     "completion_tokens": 50,
 *     "total_tokens": 75
 *   }
 * }
 * ```
 *
 * Step 3: Use with any OpenAI client
 *
 * Python:
 * ```python
 * from openai import OpenAI
 *
 * client = OpenAI(
 *     base_url="http://localhost:8080/v1",
 *     api_key="not-needed"
 * )
 *
 * response = client.chat.completions.create(
 *     model="my-model",
 *     messages=[{"role": "user", "content": "Hello!"}]
 * )
 * print(response.choices[0].message.content)
 * ```
 */
