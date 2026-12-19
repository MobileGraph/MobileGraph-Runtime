package io.mobilegraph.runtime.samples

/**
 * Sample: Streaming Chat Completion
 *
 * Demonstrates streaming responses via Server-Sent Events (SSE).
 */

/*
 * Request with stream=true:
 *
 * ```bash
 * curl -N -X POST http://localhost:8080/v1/chat/completions \
 *   -H "Content-Type: application/json" \
 *   -d '{
 *     "model": "my-model",
 *     "messages": [{"role": "user", "content": "Tell me a story"}],
 *     "stream": true
 *   }'
 * ```
 *
 * Response (Server-Sent Events):
 * ```
 * data: {"id":"chatcmpl-abc","object":"chat.completion.chunk","created":123,"model":"my-model","choices":[{"index":0,"delta":{"role":"assistant"},"finish_reason":null}]}
 *
 * data: {"id":"chatcmpl-abc","object":"chat.completion.chunk","created":123,"model":"my-model","choices":[{"index":0,"delta":{"content":"Once"},"finish_reason":null}]}
 *
 * data: {"id":"chatcmpl-abc","object":"chat.completion.chunk","created":123,"model":"my-model","choices":[{"index":0,"delta":{"content":" upon"},"finish_reason":null}]}
 *
 * data: {"id":"chatcmpl-abc","object":"chat.completion.chunk","created":123,"model":"my-model","choices":[{"index":0,"delta":{"content":" a"},"finish_reason":null}]}
 *
 * data: {"id":"chatcmpl-abc","object":"chat.completion.chunk","created":123,"model":"my-model","choices":[{"index":0,"delta":{"content":" time..."},"finish_reason":"stop"}]}
 *
 * data: [DONE]
 * ```
 *
 * Python streaming client:
 * ```python
 * from openai import OpenAI
 *
 * client = OpenAI(
 *     base_url="http://localhost:8080/v1",
 *     api_key="not-needed"
 * )
 *
 * stream = client.chat.completions.create(
 *     model="my-model",
 *     messages=[{"role": "user", "content": "Tell me a story"}],
 *     stream=True
 * )
 *
 * for chunk in stream:
 *     if chunk.choices[0].delta.content:
 *         print(chunk.choices[0].delta.content, end="", flush=True)
 * ```
 */
