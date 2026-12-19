package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.backends.InferenceBackend
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.common.RuntimeResult
import io.mobilegraph.runtime.core.domain.EmbeddingRequest
import io.mobilegraph.runtime.core.domain.EmbeddingResponse
import io.mobilegraph.runtime.core.service.EmbeddingService

/**
 * Default implementation of [EmbeddingService].
 */
internal class DefaultEmbeddingService(
    private val backendProvider: () -> InferenceBackend?,
) : EmbeddingService {
    override suspend fun embed(request: EmbeddingRequest): RuntimeResult<EmbeddingResponse> {
        val backend =
            backendProvider()
                ?: return RuntimeResult.failure(RuntimeException.NoModelLoaded())

        if (!backend.isModelLoaded()) {
            return RuntimeResult.failure(RuntimeException.NoModelLoaded())
        }

        return try {
            val embeddings = backend.embeddings(request.input)

            val response =
                EmbeddingResponse(
                    model = request.model,
                    data =
                    embeddings.mapIndexed { index, vector ->
                        EmbeddingResponse.EmbeddingData(
                            embedding = vector.toList(),
                            index = index,
                        )
                    },
                    usage =
                    EmbeddingResponse.EmbeddingUsage(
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
}
