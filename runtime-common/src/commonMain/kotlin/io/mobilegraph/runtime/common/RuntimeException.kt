package io.mobilegraph.runtime.common

/**
 * Base exception type for all MobileGraph Runtime errors.
 *
 * Provides a sealed hierarchy so consumers can exhaustively match
 * on error types without relying on stringly-typed error codes.
 */
public sealed class RuntimeException(
    override val message: String,
    override val cause: Throwable? = null,
) : Exception(message, cause) {

    /**
     * The model could not be found at the specified path or identifier.
     */
    public class ModelNotFound(
        public val modelId: String,
        message: String = "Model not found: $modelId",
    ) : RuntimeException(message)

    /**
     * The model failed to load (corrupt file, unsupported format, etc.).
     */
    public class ModelLoadFailed(
        public val modelId: String,
        cause: Throwable? = null,
        message: String = "Failed to load model: $modelId",
    ) : RuntimeException(message, cause)

    /**
     * A model is already loaded and the runtime does not support concurrent models.
     */
    public class ModelAlreadyLoaded(
        public val activeModelId: String,
        message: String = "Model already loaded: $activeModelId. Unload it first.",
    ) : RuntimeException(message)

    /**
     * No model is currently loaded to service inference requests.
     */
    public class NoModelLoaded(
        message: String = "No model is currently loaded",
    ) : RuntimeException(message)

    /**
     * The inference backend encountered an error during generation.
     */
    public class InferenceError(
        cause: Throwable? = null,
        message: String = "Inference error",
    ) : RuntimeException(message, cause)

    /**
     * The request was cancelled (e.g., client disconnected, timeout).
     */
    public class RequestCancelled(
        message: String = "Request was cancelled",
    ) : RuntimeException(message)

    /**
     * The request payload failed validation.
     */
    public class InvalidRequest(
        public val details: String,
        message: String = "Invalid request: $details",
    ) : RuntimeException(message)

    /**
     * The device does not have enough memory to perform the operation.
     */
    public class InsufficientMemory(
        public val requiredBytes: Long,
        public val availableBytes: Long,
        message: String = "Insufficient memory: required=${ByteSize(requiredBytes)}, available=${ByteSize(availableBytes)}",
    ) : RuntimeException(message)

    /**
     * The requested backend is not registered or available.
     */
    public class BackendNotAvailable(
        public val backendName: String,
        message: String = "Backend not available: $backendName",
    ) : RuntimeException(message)

    /**
     * The requested capability is not supported by the current backend.
     */
    public class UnsupportedCapability(
        public val capability: String,
        message: String = "Unsupported capability: $capability",
    ) : RuntimeException(message)

    /**
     * The server encountered an unexpected internal error.
     */
    public class InternalError(
        cause: Throwable? = null,
        message: String = "Internal server error",
    ) : RuntimeException(message, cause)

    /**
     * The request queue is full and cannot accept more requests.
     */
    public class QueueFull(
        public val maxSize: Int,
        message: String = "Request queue is full (max: $maxSize)",
    ) : RuntimeException(message)

    /**
     * A timeout occurred while waiting for a response.
     */
    public class Timeout(
        public val durationMs: Long,
        message: String = "Operation timed out after ${durationMs}ms",
    ) : RuntimeException(message)
}
