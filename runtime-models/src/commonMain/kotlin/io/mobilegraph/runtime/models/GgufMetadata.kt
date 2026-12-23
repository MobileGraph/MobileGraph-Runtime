package io.mobilegraph.runtime.models

import kotlinx.serialization.Serializable

/**
 * Metadata extracted directly from a .gguf binary file header.
 */
@Serializable
public data class GgufMetadata(
    /** GGUF file format version (e.g., 2 or 3). */
    val version: Int,
    /** Model architecture string (e.g., "llama", "qwen2", "gemma2", "bert"). */
    val architecture: String,
    /** Maximum context length in tokens (e.g., 2048, 4096, 8192). */
    val contextLength: Int,
    /** Embedding vector dimension size (e.g., 384, 768, 1536). */
    val embeddingLength: Int,
    /** Estimated total parameter count (e.g., 1,540,000,000 for 1.5B). */
    val parameterCount: Long,
)
