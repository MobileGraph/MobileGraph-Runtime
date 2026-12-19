package io.mobilegraph.runtime.core.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response body for a non-streaming chat completion.
 * Mirrors the OpenAI `ChatCompletion` response schema.
 */
@Serializable
public data class ChatCompletionResponse(
    /** Unique identifier for this completion. */
    val id: String,
    /** The object type, always "chat.completion". */
    @SerialName("object")
    val objectType: String = "chat.completion",
    /** Unix timestamp of when the completion was created. */
    val created: Long,
    /** The model used for this completion. */
    val model: String,
    /** List of completion choices. */
    val choices: List<Choice>,
    /** Token usage statistics. */
    val usage: Usage? = null,
) {
    @Serializable
    public data class Choice(
        /** The index of this choice in the list. */
        val index: Int,
        /** The generated message. */
        val message: ChatMessage,
        /** The reason the generation stopped. */
        @SerialName("finish_reason")
        val finishReason: String? = null,
    )
}

/**
 * A single chunk in a streaming chat completion response.
 * Mirrors the OpenAI `ChatCompletionChunk` schema.
 */
@Serializable
public data class ChatCompletionChunk(
    /** Unique identifier for this chunk (same across all chunks in a stream). */
    val id: String,
    /** The object type, always "chat.completion.chunk". */
    @SerialName("object")
    val objectType: String = "chat.completion.chunk",
    /** Unix timestamp of when the chunk was created. */
    val created: Long,
    /** The model used. */
    val model: String,
    /** List of chunk choices. */
    val choices: List<ChunkChoice>,
) {
    @Serializable
    public data class ChunkChoice(
        /** The index of this choice. */
        val index: Int,
        /** The delta content for this chunk. */
        val delta: Delta,
        /** The reason generation stopped (only present in final chunk). */
        @SerialName("finish_reason")
        val finishReason: String? = null,
    )

    @Serializable
    public data class Delta(
        /** The role (only present in the first chunk). */
        val role: ChatMessage.Role? = null,
        /** The incremental content. */
        val content: String? = null,
    )
}
