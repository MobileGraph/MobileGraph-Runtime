package io.mobilegraph.runtime.api

/**
 * Constants for the OpenAI-compatible API.
 */
public object ApiConstants {
    /** API version prefix for all routes. */
    public const val API_PREFIX: String = "/v1"

    /** Chat completions endpoint. */
    public const val CHAT_COMPLETIONS: String = "$API_PREFIX/chat/completions"

    /** Embeddings endpoint. */
    public const val EMBEDDINGS: String = "$API_PREFIX/embeddings"

    /** Models list endpoint. */
    public const val MODELS: String = "$API_PREFIX/models"

    /** Model detail endpoint (use with model ID). */
    public const val MODEL_DETAIL: String = "$API_PREFIX/models/{model_id}"

    /** Sessions list and creation endpoint. */
    public const val SESSIONS: String = "$API_PREFIX/sessions"

    /** Session detail endpoint (use with session ID). */
    public const val SESSION_DETAIL: String = "$API_PREFIX/sessions/{session_id}"

    /** Benchmark performance report endpoint. */
    public const val BENCHMARK: String = "$API_PREFIX/benchmark"

    /** Health endpoint. */
    public const val HEALTH: String = "/health"

    /** Readiness probe endpoint. */
    public const val READY: String = "/ready"

    /** Content type for JSON responses. */
    public const val CONTENT_TYPE_JSON: String = "application/json"

    /** Content type for SSE streaming responses. */
    public const val CONTENT_TYPE_SSE: String = "text/event-stream"

    /** SSE data prefix. */
    public const val SSE_DATA_PREFIX: String = "data: "

    /** SSE stream termination marker. */
    public const val SSE_DONE: String = "data: [DONE]"
}
