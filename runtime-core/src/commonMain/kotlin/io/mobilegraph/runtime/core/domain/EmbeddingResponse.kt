package io.mobilegraph.runtime.core.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response body for the embeddings endpoint.
 * Mirrors the OpenAI embeddings response schema.
 */
@Serializable
public data class EmbeddingResponse(
    /** The object type, always "list". */
    @SerialName("object")
    val objectType: String = "list",
    /** The list of embeddings. */
    val data: List<EmbeddingData>,
    /** The model used. */
    val model: String,
    /** Token usage statistics. */
    val usage: EmbeddingUsage,
) {
    @Serializable
    public data class EmbeddingData(
        /** The object type, always "embedding". */
        @SerialName("object")
        val objectType: String = "embedding",
        /** The embedding vector. */
        val embedding: List<Float>,
        /** The index of this embedding in the input list. */
        val index: Int,
    )

    @Serializable
    public data class EmbeddingUsage(
        /** Number of tokens in the input. */
        @SerialName("prompt_tokens")
        val promptTokens: Int,
        /** Total tokens used. */
        @SerialName("total_tokens")
        val totalTokens: Int,
    )
}
