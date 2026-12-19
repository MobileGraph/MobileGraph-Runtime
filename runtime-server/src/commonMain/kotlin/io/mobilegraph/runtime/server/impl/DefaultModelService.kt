package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.common.RuntimeClock
import io.mobilegraph.runtime.common.RuntimeResult
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.common.epochSeconds
import io.mobilegraph.runtime.core.domain.ModelInfo
import io.mobilegraph.runtime.core.domain.ModelListResponse
import io.mobilegraph.runtime.core.service.ModelService
import io.mobilegraph.runtime.models.ModelDescriptor
import io.mobilegraph.runtime.models.ModelManager
import io.mobilegraph.runtime.models.ModelRepository

/**
 * Default implementation of [ModelService].
 */
internal class DefaultModelService(
    private val modelManager: ModelManager,
    private val modelRepository: ModelRepository,
    private val clock: RuntimeClock,
) : ModelService {

    override suspend fun listModels(): RuntimeResult<ModelListResponse> {
        return try {
            val descriptors = modelRepository.discoverModels()
            val models = descriptors.map { it.toModelInfo() }
            RuntimeResult.success(ModelListResponse(data = models))
        } catch (e: Exception) {
            RuntimeResult.failure(
                RuntimeException.InternalError(cause = e, message = "Failed to list models")
            )
        }
    }

    override suspend fun getModel(modelId: String): RuntimeResult<ModelInfo> {
        val descriptor = modelRepository.findModel(modelId)
            ?: return RuntimeResult.failure(RuntimeException.ModelNotFound(modelId))
        return RuntimeResult.success(descriptor.toModelInfo())
    }

    override suspend fun loadModel(modelId: String): RuntimeResult<ModelInfo> {
        val descriptor = modelRepository.findModel(modelId)
            ?: return RuntimeResult.failure(RuntimeException.ModelNotFound(modelId))
        return modelManager.loadModel(descriptor).map { descriptor.toModelInfo() }
    }

    override suspend fun unloadModel(): RuntimeResult<Unit> = modelManager.unloadModel()

    override suspend fun activeModel(): ModelInfo? = modelManager.activeModel()?.toModelInfo()

    private fun ModelDescriptor.toModelInfo(): ModelInfo = ModelInfo(
        id = id,
        created = clock.epochSeconds(),
        ownedBy = "mobilegraph-runtime",
    )
}
