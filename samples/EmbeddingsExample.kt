package io.mobilegraph.runtime.samples

/**
 * Sample: Embeddings
 *
 * Demonstrates generating text embeddings locally.
 */

/*
 * ```bash
 * curl -X POST http://localhost:8080/v1/embeddings \
 *   -H "Content-Type: application/json" \
 *   -d '{
 *     "model": "my-model",
 *     "input": ["Hello world", "How are you?"]
 *   }'
 * ```
 *
 * Response:
 * ```json
 * {
 *   "object": "list",
 *   "data": [
 *     {
 *       "object": "embedding",
 *       "embedding": [0.123, -0.456, ...],
 *       "index": 0
 *     },
 *     {
 *       "object": "embedding",
 *       "embedding": [0.789, -0.012, ...],
 *       "index": 1
 *     }
 *   ],
 *   "model": "my-model",
 *   "usage": {
 *     "prompt_tokens": 6,
 *     "total_tokens": 6
 *   }
 * }
 * ```
 */
