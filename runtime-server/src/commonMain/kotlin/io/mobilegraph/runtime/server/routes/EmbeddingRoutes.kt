package io.mobilegraph.runtime.server.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.mobilegraph.runtime.api.ApiConstants
import io.mobilegraph.runtime.api.RequestValidator
import io.mobilegraph.runtime.core.domain.EmbeddingRequest
import io.mobilegraph.runtime.core.service.EmbeddingService

/**
 * Configures the `POST /v1/embeddings` route.
 */
internal fun Application.configureEmbeddingRoutes(
    embeddingService: EmbeddingService,
) {
    routing {
        post(ApiConstants.EMBEDDINGS) {
            val request = call.receive<EmbeddingRequest>()
            RequestValidator.validateEmbeddingInput(request.model, request.input)

            val result = embeddingService.embed(request)
            result.fold(
                onSuccess = { response ->
                    call.respond(HttpStatusCode.OK, response)
                },
                onFailure = { error ->
                    throw error
                },
            )
        }
    }
}
