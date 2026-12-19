package io.mobilegraph.runtime.core.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Token usage statistics for a completion request.
 * Shared by both chat completions and embeddings.
 */
@Serializable
public data class Usage(
    /** Number of tokens in the prompt. */
    @SerialName("prompt_tokens")
    val promptTokens: Int,
    /** Number of tokens in the generated completion. */
    @SerialName("completion_tokens")
    val completionTokens: Int,
    /** Total tokens used (prompt + completion). */
    @SerialName("total_tokens")
    val totalTokens: Int,
)
