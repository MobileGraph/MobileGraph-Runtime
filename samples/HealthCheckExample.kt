package io.mobilegraph.runtime.samples

/**
 * Sample: Health Check
 *
 * Demonstrates monitoring the runtime status.
 */

/*
 * Health endpoint:
 * ```bash
 * curl http://localhost:8080/health
 * ```
 *
 * Response:
 * ```json
 * {
 *   "status": "UP",
 *   "version": "0.1.0-alpha01",
 *   "uptimeMs": 12345,
 *   "activeModel": "my-model",
 *   "activeSessions": 0,
 *   "queuedRequests": 0,
 *   "components": {
 *     "runtime": "UP",
 *     "model": "UP"
 *   }
 * }
 * ```
 *
 * Readiness probe:
 * ```bash
 * curl http://localhost:8080/ready
 * # Returns: 200 OK  or  503 Not Ready
 * ```
 *
 * List models:
 * ```bash
 * curl http://localhost:8080/v1/models
 * ```
 *
 * Response:
 * ```json
 * {
 *   "object": "list",
 *   "data": [
 *     {
 *       "id": "my-model",
 *       "object": "model",
 *       "created": 1234567890,
 *       "owned_by": "mobilegraph-runtime"
 *     }
 *   ]
 * }
 * ```
 */
