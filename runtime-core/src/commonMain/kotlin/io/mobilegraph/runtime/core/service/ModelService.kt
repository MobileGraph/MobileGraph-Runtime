package io.mobilegraph.runtime.core.service

import io.mobilegraph.runtime.common.RuntimeResult
import io.mobilegraph.runtime.core.domain.ModelInfo
import io.mobilegraph.runtime.core.domain.ModelListResponse

/**
 * Service for managing model lifecycle and metadata.
 *
 * Orchestrates model loading/unloading through the [ModelManager]
 * and exposes model information for the API layer.
 */
public interface ModelService {

    /**
     * Returns a list of all available models.
     */
    public suspend fun listModels(): RuntimeResult<ModelListResponse>

    /**
     * Returns information about a specific model.
     *
     * @param modelId the model identifier
     */
    public suspend fun getModel(modelId: String): RuntimeResult<ModelInfo>

    /**
     * Loads a model and makes it available for inference.
     *
     * @param modelId the model identifier
     */
    public suspend fun loadModel(modelId: String): RuntimeResult<ModelInfo>

    /**
     * Unloads the currently active model, freeing resources.
     */
    public suspend fun unloadModel(): RuntimeResult<Unit>

    /**
     * Returns the currently loaded model, if any.
     */
    public suspend fun activeModel(): ModelInfo?
}
