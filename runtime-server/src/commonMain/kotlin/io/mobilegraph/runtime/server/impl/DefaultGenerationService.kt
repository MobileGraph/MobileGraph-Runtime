package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.backends.GenerationResult
import io.mobilegraph.runtime.backends.GenerationToken
import io.mobilegraph.runtime.backends.InferenceBackend
import io.mobilegraph.runtime.common.RuntimeClock
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.common.RuntimeResult
import io.mobilegraph.runtime.common.epochSeconds
import io.mobilegraph.runtime.common.generateUUID
import io.mobilegraph.runtime.core.domain.*
import io.mobilegraph.runtime.core.service.GenerationService
import io.mobilegraph.runtime.core.service.ModelService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Default implementation of [GenerationService].
 *
 * Routes chat completion requests to the active [InferenceBackend],
 * automatically reloading requested models if unloaded or idle.
 */
internal class DefaultGenerationService(
    private val backendProvider: () -> InferenceBackend?,
    private val modelServiceProvider: (() -> ModelService)? = null,
    private val clock: RuntimeClock,
) : GenerationService {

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

    override suspend fun complete(
        request: ChatCompletionRequest,
    ): RuntimeResult<ChatCompletionResponse> = try {
        val backend = ensureModelLoaded(request.model)
        val params = GenerationParams.fromRequest(request)
        val result: GenerationResult = backend.generate(request.messages, params)

        val response = ChatCompletionResponse(
            id = "chatcmpl-${generateUUID()}",
            created = clock.epochSeconds(),
            model = request.model,
            choices = listOf(
                ChatCompletionResponse.Choice(
                    index = 0,
                    message = ChatMessage(
                        role = ChatMessage.Role.ASSISTANT,
                        content = result.text,
                    ),
                    finishReason = "stop",
                ),
            ),
            usage = Usage(
                promptTokens = result.promptTokens,
                completionTokens = result.completionTokens,
                totalTokens = result.promptTokens + result.completionTokens,
            ),
        )

        RuntimeResult.success(response)
    } catch (e: RuntimeException) {
        RuntimeResult.failure(e)
    } catch (e: Exception) {
        RuntimeResult.failure(
            RuntimeException.InferenceError(cause = e, message = e.message ?: "Generation failed"),
        )
    }

    override fun completeStream(
        request: ChatCompletionRequest,
    ): Flow<ChatCompletionChunk> = flow {
        val backend = ensureModelLoaded(request.model)

        val params = GenerationParams.fromRequest(request)
        val completionId = "chatcmpl-${generateUUID()}"
        val created = clock.epochSeconds()
        var isFirstChunk = true

        backend.generateStream(request.messages, params).collect { token: GenerationToken ->
            val chunk = ChatCompletionChunk(
                id = completionId,
                created = created,
                model = request.model,
                choices = listOf(
                    ChatCompletionChunk.ChunkChoice(
                        index = 0,
                        delta = ChatCompletionChunk.Delta(
                            role = if (isFirstChunk) ChatMessage.Role.ASSISTANT else null,
                            content = token.text,
                        ),
                        finishReason = if (token.isLast) (token.finishReason ?: "stop") else null,
                    ),
                ),
            )
            isFirstChunk = false
            emit(chunk)
        }
    }

    override suspend fun cancel(requestId: String) {
        backendProvider()?.cancel()
    }
}
