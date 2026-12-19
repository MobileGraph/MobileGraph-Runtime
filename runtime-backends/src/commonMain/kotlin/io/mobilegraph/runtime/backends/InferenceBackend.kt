package io.mobilegraph.runtime.backends

import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.flow.Flow

/**
 * Core abstraction for inference backends.
 *
 * Every inference engine (llama.cpp, MediaPipe, ONNX, etc.) must
 * implement this interface to plug into the runtime.
 *
 * **Contract:**
 * - [loadModel] must be called before [generate] or [embeddings].
 * - Only one model may be loaded at a time.
 * - Implementations must be thread-safe.
 * - [cancel] should attempt best-effort cancellation of in-progress generation.
 *
 * @see BackendFactory for creating instances
 * @see BackendRegistry for discovering available backends
 */
public interface InferenceBackend {
    /**
     * Returns metadata about this backend.
     */
    public val info: BackendInfo

    /**
     * Loads a model from the given path.
     *
     * @param modelPath absolute path to the model file
     * @param config backend-specific configuration
     * @throws io.mobilegraph.runtime.common.RuntimeException.ModelLoadFailed on failure
     */
    public suspend fun loadModel(
        modelPath: String,
        config: BackendConfig = BackendConfig(),
    )

    /**
     * Unloads the currently loaded model and frees resources.
     */
    public suspend fun unloadModel()

    /**
     * Returns true if a model is currently loaded and ready.
     */
    public fun isModelLoaded(): Boolean

    /**
     * Generates a complete response for the given messages.
     *
     * @param messages the conversation history
     * @param params generation parameters
     * @return the generated text and token usage
     */
    public suspend fun generate(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): GenerationResult

    /**
     * Generates a streaming response, emitting tokens as they are produced.
     *
     * @param messages the conversation history
     * @param params generation parameters
     * @return a flow of token-level results
     */
    public fun generateStream(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): Flow<GenerationToken>

    /**
     * Generates embeddings for the given texts.
     *
     * @param texts the input texts to embed
     * @return embedding vectors for each input
     * @throws io.mobilegraph.runtime.common.RuntimeException.UnsupportedCapability if not supported
     */
    public suspend fun embeddings(texts: List<String>): List<FloatArray>

    /**
     * Cancels any in-progress generation.
     * Best-effort; may not take effect immediately.
     */
    public suspend fun cancel()

    /**
     * Returns the health status of this backend.
     */
    public fun health(): BackendHealth
}

/**
 * Result of a complete (non-streaming) generation.
 */
public data class GenerationResult(
    /** The generated text. */
    val text: String,
    /** Number of tokens in the prompt. */
    val promptTokens: Int,
    /** Number of tokens generated. */
    val completionTokens: Int,
    /** Generation time in milliseconds. */
    val generationTimeMs: Long,
)

/**
 * A single token emitted during streaming generation.
 */
public data class GenerationToken(
    /** The token text. */
    val text: String,
    /** Whether this is the final token. */
    val isLast: Boolean = false,
    /** The reason generation stopped (only set when isLast=true). */
    val finishReason: String? = null,
)
