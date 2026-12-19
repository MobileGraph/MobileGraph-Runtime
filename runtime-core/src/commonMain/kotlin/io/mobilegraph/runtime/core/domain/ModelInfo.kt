package io.mobilegraph.runtime.core.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Metadata for a model, returned by the models endpoint.
 * Mirrors the OpenAI `Model` object.
 */
@Serializable
public data class ModelInfo(
    /** The model identifier. */
    val id: String,
    /** The object type, always "model". */
    @SerialName("object")
    val objectType: String = "model",
    /** Unix timestamp of when the model was created/registered. */
    val created: Long,
    /** The organization that owns the model. */
    @SerialName("owned_by")
    val ownedBy: String = "mobilegraph-runtime",
)

/**
 * Response body for `GET /v1/models`.
 */
@Serializable
public data class ModelListResponse(
    /** The object type, always "list". */
    @SerialName("object")
    val objectType: String = "list",
    /** The list of available models. */
    val data: List<ModelInfo>,
)
