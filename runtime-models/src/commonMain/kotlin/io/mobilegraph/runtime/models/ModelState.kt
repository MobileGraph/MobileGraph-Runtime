package io.mobilegraph.runtime.models

/**
 * Represents the lifecycle state of a model.
 */
public sealed class ModelState {
    /** No model is loaded. */
    public data object Idle : ModelState()

    /** A model is being loaded. */
    public data class Loading(
        val modelId: String,
    ) : ModelState()

    /** A model is loaded and ready for inference. */
    public data class Ready(
        val modelId: String,
    ) : ModelState()

    /** A model is being unloaded. */
    public data class Unloading(
        val modelId: String,
    ) : ModelState()

    /** A model failed to load. */
    public data class Error(
        val modelId: String,
        val error: Throwable,
    ) : ModelState()
}
