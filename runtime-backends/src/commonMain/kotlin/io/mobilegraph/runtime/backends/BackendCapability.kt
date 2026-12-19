package io.mobilegraph.runtime.backends

/**
 * Capabilities that a backend may support.
 *
 * Used by the runtime to validate whether a backend can
 * handle a specific type of request.
 */
public enum class BackendCapability {
    /** Supports chat completion generation. */
    CHAT_COMPLETION,

    /** Supports text embedding generation. */
    EMBEDDING,

    /** Supports streaming token generation. */
    STREAMING,

    /** Supports GPU-accelerated inference. */
    GPU_ACCELERATION,

    /** Supports KV cache reuse across requests. */
    KV_CACHE_REUSE,

    /** Supports model quantization formats. */
    QUANTIZATION,
}
