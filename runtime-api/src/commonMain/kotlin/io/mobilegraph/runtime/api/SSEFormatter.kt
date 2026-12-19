package io.mobilegraph.runtime.api

import io.mobilegraph.runtime.core.domain.ChatCompletionChunk
import kotlinx.serialization.json.Json

/**
 * Formats data for Server-Sent Events (SSE) streaming responses.
 *
 * Follows the SSE specification where each event is prefixed with
 * "data: " and terminated with a double newline.
 */
public object SSEFormatter {

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    /**
     * Formats a [ChatCompletionChunk] as an SSE data line.
     *
     * @return "data: {json}\n\n"
     */
    public fun formatChunk(chunk: ChatCompletionChunk): String {
        val jsonString = json.encodeToString(ChatCompletionChunk.serializer(), chunk)
        return "${ApiConstants.SSE_DATA_PREFIX}$jsonString\n\n"
    }

    /**
     * Returns the SSE stream termination marker.
     *
     * @return "data: [DONE]\n\n"
     */
    public fun formatDone(): String {
        return "${ApiConstants.SSE_DONE}\n\n"
    }
}
