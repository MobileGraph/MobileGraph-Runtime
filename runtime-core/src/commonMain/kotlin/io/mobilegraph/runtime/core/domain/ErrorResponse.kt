package io.mobilegraph.runtime.core.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * OpenAI-compatible error response.
 */
@Serializable
public data class ErrorResponse(
    val error: ErrorBody,
) {
    @Serializable
    public data class ErrorBody(
        /** A human-readable error message. */
        val message: String,
        /** The error type (e.g., "invalid_request_error", "server_error"). */
        val type: String,
        /** The parameter that caused the error (if applicable). */
        val param: String? = null,
        /** The error code (if applicable). */
        val code: String? = null,
    )

    public companion object {
        public fun invalidRequest(message: String, param: String? = null): ErrorResponse =
            ErrorResponse(
                error = ErrorBody(
                    message = message,
                    type = "invalid_request_error",
                    param = param,
                )
            )

        public fun serverError(message: String): ErrorResponse =
            ErrorResponse(
                error = ErrorBody(
                    message = message,
                    type = "server_error",
                )
            )

        public fun modelNotFound(modelId: String): ErrorResponse =
            ErrorResponse(
                error = ErrorBody(
                    message = "The model '$modelId' does not exist",
                    type = "invalid_request_error",
                    param = "model",
                    code = "model_not_found",
                )
            )

        public fun serviceUnavailable(message: String = "Service temporarily unavailable"): ErrorResponse =
            ErrorResponse(
                error = ErrorBody(
                    message = message,
                    type = "server_error",
                    code = "service_unavailable",
                )
            )
    }
}
