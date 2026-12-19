package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.backends.InferenceBackend
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.common.RuntimeResult
import io.mobilegraph.runtime.core.domain.EmbeddingRequest
import io.mobilegraph.runtime.core.domain.EmbeddingResponse
import io.mobilegraph.runtime.core.service.EmbeddingService
import io.mobilegraph.runtime.core.service.ModelService

/**
 * Default implementation of [EmbeddingService].
 *
 * Routes embedding requests to the active [InferenceBackend],
 * automatically reloading requested models if unloaded or idle.
 */
internal class DefaultEmbeddingService(
    private val backendProvider: () -> InferenceBackend?,
    private val modelServiceProvider: (() -> ModelService)? = null,
) : EmbeddingService {

    private suspend fun ensureModelLoaded(requestedModelId: String): InferenceBackend {
        var backend = backendProvider()
        if (backend == null || !backend.isModelLoaded()) {
            val modelService = modelServiceProvider?.invoke()
            if (modelService != null) {
                modelService.loadModel(requestedModelId).getOrThrow()
                backend = backendProvider()
            }
        }
        return backend ?: throw RuntimeException.NoModelLoaded()
    }

    override suspend fun embed(request: EmbeddingRequest): RuntimeResult<EmbeddingResponse> = try {
        val backend = ensureModelLoaded(request.model)
        val embeddings = backend.embeddings(request.input)

        val response = EmbeddingResponse(
            model = request.model,
            data = embeddings.mapIndexed { index, vector ->
                EmbeddingResponse.EmbeddingData(
                    embedding = vector.toList(),
                    index = index,
                )
            },
            usage = EmbeddingResponse.EmbeddingUsage(
                promptTokens = request.input.sumOf { it.length / 4 }.coerceAtLeast(1),
                totalTokens = request.input.sumOf { it.length / 4 }.coerceAtLeast(1),
            ),
        )

        RuntimeResult.success(response)
    } catch (e: RuntimeException) {
        RuntimeResult.failure(e)
    } catch (e: Exception) {
        RuntimeResult.failure(
            RuntimeException.InferenceError(cause = e, message = e.message ?: "Embedding failed"),
        )
    }
}
