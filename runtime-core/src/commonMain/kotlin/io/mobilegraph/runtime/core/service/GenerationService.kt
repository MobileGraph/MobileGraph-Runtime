package io.mobilegraph.runtime.core.service

import io.mobilegraph.runtime.common.RuntimeResult
import io.mobilegraph.runtime.core.domain.ChatCompletionChunk
import io.mobilegraph.runtime.core.domain.ChatCompletionRequest
import io.mobilegraph.runtime.core.domain.ChatCompletionResponse
import kotlinx.coroutines.flow.Flow

/**
 * Service responsible for processing chat completion requests.
 *
 * Routes requests to the active inference backend and handles
 * both streaming and non-streaming generation.
 */
public interface GenerationService {

    /**
     * Generates a complete chat completion response.
     *
     * @param request the chat completion request
     * @return the completion response or an error
     */
    public suspend fun complete(
        request: ChatCompletionRequest,
    ): RuntimeResult<ChatCompletionResponse>

    /**
     * Generates a streaming chat completion response.
     *
     * Each emitted [ChatCompletionChunk] contains an incremental
     * token delta. The stream completes when the model finishes
     * generating or hits a stop condition.
     *
     * @param request the chat completion request (stream=true expected)
     * @return a flow of completion chunks
     */
    public fun completeStream(
        request: ChatCompletionRequest,
    ): Flow<ChatCompletionChunk>

    /**
     * Cancels an in-progress generation by request ID.
     */
    public suspend fun cancel(requestId: String)
}
