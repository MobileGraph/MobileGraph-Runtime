package io.mobilegraph.runtime.api

import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.core.domain.ChatCompletionRequest

/**
 * Validates incoming API requests before they reach service layer.
 */
public object RequestValidator {
    /**
     * Validates a [ChatCompletionRequest].
     *
     * @throws RuntimeException.InvalidRequest if validation fails
     */
    public fun validate(request: ChatCompletionRequest) {
        if (request.model.isBlank()) {
            throw RuntimeException.InvalidRequest("'model' is required")
        }
        if (request.messages.isEmpty()) {
            throw RuntimeException.InvalidRequest("'messages' must not be empty")
        }
        request.temperature?.let { temp ->
            if (temp < 0.0 || temp > 2.0) {
                throw RuntimeException.InvalidRequest("'temperature' must be between 0 and 2")
            }
        }
        request.topP?.let { topP ->
            if (topP < 0.0 || topP > 1.0) {
                throw RuntimeException.InvalidRequest("'top_p' must be between 0 and 1")
            }
        }
        request.maxTokens?.let { max ->
            if (max <= 0) {
                throw RuntimeException.InvalidRequest("'max_tokens' must be positive")
            }
        }
        request.n?.let { n ->
            if (n != 1) {
                throw RuntimeException.InvalidRequest("'n' must be 1 (only single completion supported)")
            }
        }
        request.presencePenalty?.let { pp ->
            if (pp < -2.0 || pp > 2.0) {
                throw RuntimeException.InvalidRequest("'presence_penalty' must be between -2 and 2")
            }
        }
        request.frequencyPenalty?.let { fp ->
            if (fp < -2.0 || fp > 2.0) {
                throw RuntimeException.InvalidRequest("'frequency_penalty' must be between -2 and 2")
            }
        }
    }

    /**
     * Validates an embedding request input.
     *
     * @throws RuntimeException.InvalidRequest if validation fails
     */
    public fun validateEmbeddingInput(
        model: String,
        input: List<String>,
    ) {
        if (model.isBlank()) {
            throw RuntimeException.InvalidRequest("'model' is required")
        }
        if (input.isEmpty()) {
            throw RuntimeException.InvalidRequest("'input' must not be empty")
        }
        input.forEachIndexed { index, text ->
            if (text.isBlank()) {
                throw RuntimeException.InvalidRequest("'input[$index]' must not be blank")
            }
        }
    }
}
