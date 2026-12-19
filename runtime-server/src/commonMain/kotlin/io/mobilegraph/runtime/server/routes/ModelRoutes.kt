package io.mobilegraph.runtime.server.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.mobilegraph.runtime.api.ApiConstants
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.core.service.ModelService

/**
 * Configures model management routes.
 *
 * - `GET /v1/models` — list all available models
 * - `GET /v1/models/{model_id}` — get model details
 */
internal fun Application.configureModelRoutes(
    modelService: ModelService,
) {
    routing {
        get(ApiConstants.MODELS) {
            val result = modelService.listModels()
            result.fold(
                onSuccess = { response ->
                    call.respond(HttpStatusCode.OK, response)
                },
                onFailure = { error ->
                    throw error
                },
            )
        }

        get("${ApiConstants.MODELS}/{model_id}") {
            val modelId = call.parameters["model_id"]
                ?: throw RuntimeException.InvalidRequest("model_id parameter is required")

            val result = modelService.getModel(modelId)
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
