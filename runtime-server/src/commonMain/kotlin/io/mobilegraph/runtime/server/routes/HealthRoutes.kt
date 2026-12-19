package io.mobilegraph.runtime.server.routes

import io.mobilegraph.runtime.api.ApiConstants
import io.mobilegraph.runtime.core.service.HealthService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/**
 * Configures health check routes.
 *
 * - `GET /health` — full health status
 * - `GET /ready` — readiness probe (returns 200 or 503)
 */
internal fun Application.configureHealthRoutes(
    healthService: HealthService,
) {
    routing {
        get(ApiConstants.HEALTH) {
            val health = healthService.health()
            call.respond(HttpStatusCode.OK, health)
        }

        get(ApiConstants.READY) {
            if (healthService.isReady()) {
                call.respondText("OK", status = HttpStatusCode.OK)
            } else {
                call.respondText("Not Ready", status = HttpStatusCode.ServiceUnavailable)
            }
        }
    }
}
