package io.mobilegraph.runtime.core.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body for the embeddings endpoint.
 * Mirrors the OpenAI `POST /v1/embeddings` request schema.
 */
@Serializable
public data class EmbeddingRequest(
    /** The input text(s) to embed. Can be a string or list of strings. */
    val input: List<String>,
    /** ID of the model to use. */
    val model: String,
    /** The encoding format for the embeddings. */
    @SerialName("encoding_format")
    val encodingFormat: String? = null,
    /** A unique identifier representing your end-user. */
    val user: String? = null,
)
