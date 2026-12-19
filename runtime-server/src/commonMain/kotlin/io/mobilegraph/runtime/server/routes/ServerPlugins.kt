package io.mobilegraph.runtime.server.routes

import io.mobilegraph.runtime.api.ErrorMapper
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.common.RuntimeLogger
import io.mobilegraph.runtime.core.domain.ErrorResponse
import io.mobilegraph.runtime.core.domain.RuntimeConfig
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import kotlinx.serialization.json.Json

/**
 * Configures Ktor server plugins: content negotiation, CORS,
 * error handling, and request logging.
 */
internal fun Application.configureServerPlugins(
    config: RuntimeConfig,
    logger: RuntimeLogger,
) {
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = false
            isLenient = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        })
    }

    if (config.corsEnabled) {
        install(CORS) {
            anyHost()
            allowHeader(HttpHeaders.ContentType)
            allowHeader(HttpHeaders.Authorization)
            allowMethod(HttpMethod.Get)
            allowMethod(HttpMethod.Post)
            allowMethod(HttpMethod.Options)
        }
    }

    install(StatusPages) {
        exception<RuntimeException> { call, cause ->
            val (statusCode, errorResponse) = ErrorMapper.map(cause)
            call.respond(HttpStatusCode.fromValue(statusCode), errorResponse)
        }
        exception<Throwable> { call, cause ->
            logger.e("StatusPages", cause) { "Unhandled exception: ${cause.message}" }
            val (statusCode, errorResponse) = ErrorMapper.mapGeneric(cause)
            call.respond(HttpStatusCode.fromValue(statusCode), errorResponse)
        }
    }
}
