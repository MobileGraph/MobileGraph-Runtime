package io.mobilegraph.runtime.server.routes

import io.mobilegraph.runtime.api.ApiConstants
import io.mobilegraph.runtime.api.RequestValidator
import io.mobilegraph.runtime.api.SSEFormatter
import io.mobilegraph.runtime.core.domain.ChatCompletionRequest
import io.mobilegraph.runtime.core.service.GenerationService
import io.mobilegraph.runtime.core.service.MetricsCollector
import io.mobilegraph.runtime.core.service.RequestQueue
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.common.generateUUID
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.utils.io.writeStringUtf8

/**
 * Configures the `POST /v1/chat/completions` route.
 *
 * Supports both streaming (SSE) and non-streaming responses
 * based on the `stream` field in the request.
 */
internal fun Application.configureChatCompletionRoutes(
    generationService: GenerationService,
    requestQueue: RequestQueue,
    metricsCollector: MetricsCollector,
    clock: io.mobilegraph.runtime.common.RuntimeClock = io.mobilegraph.runtime.common.SystemClock,
) {
    routing {
        post(ApiConstants.CHAT_COMPLETIONS) {
            val request = call.receive<ChatCompletionRequest>()
            RequestValidator.validate(request)

            val requestId = generateUUID()

            if (!requestQueue.enqueue(requestId)) {
                throw RuntimeException.QueueFull(requestQueue.maxSize())
            }

            try {
                val startTime = clock.now().toEpochMilliseconds()

                if (request.stream == true) {
                    // Streaming response via SSE
                    call.respondBytesWriter(
                        contentType = ContentType.Text.EventStream,
                        status = HttpStatusCode.OK,
                    ) {
                        generationService.completeStream(request).collect { chunk ->
                            writeStringUtf8(SSEFormatter.formatChunk(chunk))
                            flush()
                        }
                        writeStringUtf8(SSEFormatter.formatDone())
                        flush()
                    }
                } else {
                    // Non-streaming response
                    val result = generationService.complete(request)
                    result.fold(
                        onSuccess = { response ->
                            val duration = clock.now().toEpochMilliseconds() - startTime
                            metricsCollector.recordRequest(
                                durationMs = duration,
                                tokenCount = response.usage?.totalTokens ?: 0,
                            )
                            call.respond(HttpStatusCode.OK, response)
                        },
                        onFailure = { error ->
                            metricsCollector.recordError(error.message)
                            throw error
                        },
                    )
                }
            } finally {
                requestQueue.complete(requestId)
            }
        }
    }
}
