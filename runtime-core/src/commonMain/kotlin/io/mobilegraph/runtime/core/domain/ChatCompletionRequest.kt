package io.mobilegraph.runtime.core.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body for the chat completions endpoint.
 * Mirrors the OpenAI `POST /v1/chat/completions` request schema.
 */
@Serializable
public data class ChatCompletionRequest(
    /** ID of the model to use. */
    val model: String,
    /** The messages to generate chat completions for. */
    val messages: List<ChatMessage>,
    /** Sampling temperature between 0 and 2. */
    val temperature: Double? = null,
    /** Nucleus sampling: consider tokens with top_p probability mass. */
    @SerialName("top_p")
    val topP: Double? = null,
    /** Number of completions to generate. */
    val n: Int? = null,
    /** If true, partial message deltas will be sent as SSE events. */
    val stream: Boolean? = null,
    /** Up to 4 sequences where the API will stop generating. */
    val stop: List<String>? = null,
    /** Maximum number of tokens to generate. */
    @SerialName("max_tokens")
    val maxTokens: Int? = null,
    /** Penalizes tokens based on their presence in the text so far. */
    @SerialName("presence_penalty")
    val presencePenalty: Double? = null,
    /** Penalizes tokens based on their frequency in the text so far. */
    @SerialName("frequency_penalty")
    val frequencyPenalty: Double? = null,
    /** A unique identifier representing your end-user. */
    val user: String? = null,
    /** Random seed for deterministic generation. */
    val seed: Int? = null,
)
