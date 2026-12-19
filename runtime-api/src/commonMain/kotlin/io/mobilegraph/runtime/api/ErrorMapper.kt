package io.mobilegraph.runtime.api

import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.core.domain.ErrorResponse

/**
 * Maps domain exceptions to OpenAI-compatible error responses
 * and HTTP status codes.
 */
public object ErrorMapper {
    /**
     * Maps a [RuntimeException] to an [ErrorResponse] and HTTP status code.
     */
    public fun map(exception: RuntimeException): Pair<Int, ErrorResponse> = when (exception) {
        is RuntimeException.InvalidRequest ->
            400 to
                ErrorResponse.invalidRequest(
                    message = exception.message,
                    param = exception.details,
                )

        is RuntimeException.ModelNotFound ->
            404 to
                ErrorResponse.modelNotFound(
                    modelId = exception.modelId,
                )

        is RuntimeException.NoModelLoaded ->
            503 to
                ErrorResponse.serviceUnavailable(
                    message = "No model is currently loaded. Load a model first.",
                )

        is RuntimeException.ModelAlreadyLoaded ->
            409 to
                ErrorResponse(
                    error =
                    ErrorResponse.ErrorBody(
                        message = exception.message,
                        type = "invalid_request_error",
                        code = "model_already_loaded",
                    ),
                )

        is RuntimeException.ModelLoadFailed ->
            500 to
                ErrorResponse.serverError(
                    message = "Failed to load model: ${exception.modelId}",
                )

        is RuntimeException.InferenceError ->
            500 to
                ErrorResponse.serverError(
                    message = exception.message,
                )

        is RuntimeException.RequestCancelled ->
            499 to
                ErrorResponse(
                    error =
                    ErrorResponse.ErrorBody(
                        message = "Request cancelled",
                        type = "invalid_request_error",
                        code = "request_cancelled",
                    ),
                )

        is RuntimeException.InsufficientMemory ->
            507 to
                ErrorResponse(
                    error =
                    ErrorResponse.ErrorBody(
                        message = exception.message,
                        type = "server_error",
                        code = "insufficient_memory",
                    ),
                )

        is RuntimeException.BackendNotAvailable ->
            503 to
                ErrorResponse.serviceUnavailable(
                    message = "Backend not available: ${exception.backendName}",
                )

        is RuntimeException.UnsupportedCapability ->
            400 to
                ErrorResponse.invalidRequest(
                    message = "Unsupported capability: ${exception.capability}",
                )

        is RuntimeException.QueueFull ->
            429 to
                ErrorResponse(
                    error =
                    ErrorResponse.ErrorBody(
                        message = exception.message,
                        type = "server_error",
                        code = "rate_limit_exceeded",
                    ),
                )

        is RuntimeException.Timeout ->
            504 to
                ErrorResponse(
                    error =
                    ErrorResponse.ErrorBody(
                        message = exception.message,
                        type = "server_error",
                        code = "timeout",
                    ),
                )

        is RuntimeException.InternalError ->
            500 to
                ErrorResponse.serverError(
                    message = exception.message,
                )
    }

    /**
     * Maps a generic [Throwable] to an error response.
     */
    public fun mapGeneric(throwable: Throwable): Pair<Int, ErrorResponse> = if (throwable is RuntimeException) {
        map(throwable)
    } else {
        500 to
            ErrorResponse.serverError(
                message = throwable.message ?: "Internal server error",
            )
    }
}
