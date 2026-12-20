package io.mobilegraph.runtime.server.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.mobilegraph.runtime.api.ApiConstants
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.core.service.SessionManager

/**
 * Configures session management routes.
 *
 * - `POST /v1/sessions` — create a new session
 * - `GET /v1/sessions` — return session count
 * - `DELETE /v1/sessions/{session_id}` — destroy session and clear KV cache
 */
internal fun Application.configureSessionRoutes(
    sessionManager: SessionManager,
) {
    routing {
        post(ApiConstants.SESSIONS) {
            val sessionId = sessionManager.createSession()
            call.respond(HttpStatusCode.Created, mapOf("session_id" to sessionId))
        }

        get(ApiConstants.SESSIONS) {
            val count = sessionManager.sessionCount()
            call.respond(HttpStatusCode.OK, mapOf("active_sessions" to count))
        }

        delete(ApiConstants.SESSION_DETAIL) {
            val sessionId = call.parameters["session_id"]
                ?: throw RuntimeException.InvalidRequest("session_id parameter is required")

            if (!sessionManager.hasSession(sessionId)) {
                throw RuntimeException.InvalidRequest("Session $sessionId not found")
            }

            sessionManager.destroySession(sessionId)
            call.respond(HttpStatusCode.OK, mapOf("status" to "destroyed", "session_id" to sessionId))
        }
    }
}
