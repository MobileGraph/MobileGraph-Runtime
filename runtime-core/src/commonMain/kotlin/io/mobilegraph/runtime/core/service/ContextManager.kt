package io.mobilegraph.runtime.core.service

import io.mobilegraph.runtime.core.domain.ChatMessage

/**
 * Manages the context window for inference requests.
 *
 * Responsible for fitting conversation history within the model's
 * maximum context length, applying truncation strategies when needed.
 */
public interface ContextManager {

    /**
     * Trims the message list to fit within the given context length.
     *
     * The system message (if present) is always preserved.
     * Oldest user/assistant messages are dropped first.
     *
     * @param messages the full conversation history
     * @param maxTokens the maximum context length in tokens
     * @return the trimmed message list
     */
    public fun fitToContext(
        messages: List<ChatMessage>,
        maxTokens: Int,
    ): List<ChatMessage>

    /**
     * Estimates the token count for a list of messages.
     *
     * This is an approximation (typically ~4 chars per token)
     * until a proper tokenizer is integrated.
     */
    public fun estimateTokenCount(messages: List<ChatMessage>): Int
}
