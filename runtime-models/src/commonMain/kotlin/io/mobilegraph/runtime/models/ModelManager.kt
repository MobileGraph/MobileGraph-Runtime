package io.mobilegraph.runtime.models

import io.mobilegraph.runtime.common.RuntimeResult
import kotlinx.coroutines.flow.StateFlow

/**
 * Manages the lifecycle of AI models in the runtime.
 *
 * Responsible for loading, unloading, and tracking model state.
 * Only one model may be active at a time.
 */
public interface ModelManager {

    /**
     * Observable state of the currently managed model.
     */
    public val modelState: StateFlow<ModelState>

    /**
     * Loads a model by its descriptor.
     *
     * If another model is already loaded, it will be unloaded first.
     *
     * @param descriptor the model to load
     * @return success or error
     */
    public suspend fun loadModel(descriptor: ModelDescriptor): RuntimeResult<Unit>

    /**
     * Unloads the currently active model.
     */
    public suspend fun unloadModel(): RuntimeResult<Unit>

    /**
     * Returns the descriptor of the currently loaded model, if any.
     */
    public fun activeModel(): ModelDescriptor?

    /**
     * Returns true if a model is currently loaded and ready.
     */
    public fun isModelReady(): Boolean
}
