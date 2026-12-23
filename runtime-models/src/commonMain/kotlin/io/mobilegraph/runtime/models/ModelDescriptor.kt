package io.mobilegraph.runtime.models

import io.mobilegraph.runtime.common.ByteSize
import kotlinx.serialization.Serializable

/**
 * Describes a model file discovered on device.
 *
 * This is the internal representation used by [ModelRepository]
 * and [ModelManager], separate from the OpenAI [ModelInfo] API response.
 */
@Serializable
public data class ModelDescriptor(
    /** Unique identifier (typically the filename without extension). */
    val id: String,
    /** Absolute path to the model file on device. */
    val path: String,
    /** The model file format. */
    val format: ModelFormat,
    /** File size in bytes. */
    val sizeBytes: Long,
    /** Human-readable file size. */
    val displaySize: String = ByteSize(sizeBytes).toString(),
    /** Quantization type (e.g., "Q4_K_M", "Q5_K_S"). Null if unknown. */
    val quantization: String? = "Q4_K_M",
    /** Optional human-readable name. */
    val displayName: String? = null,
    /** Maximum context length in tokens (extracted from GGUF header). */
    val contextLength: Int? = null,
    /** Embedding vector dimension size (extracted from GGUF header). */
    val embeddingLength: Int? = null,
    /** Model architecture name (e.g. "llama", "qwen2", "gemma2"). */
    val architecture: String? = null,
)
