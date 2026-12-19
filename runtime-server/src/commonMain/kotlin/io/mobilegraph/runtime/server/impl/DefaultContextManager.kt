package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.service.ContextManager

/**
 * Default [ContextManager] with character-based token estimation.
 */
internal class DefaultContextManager : ContextManager {
    private val charsPerToken = 4
    private val messageOverhead = 4

    override fun fitToContext(
        messages: List<ChatMessage>,
        maxTokens: Int,
    ): List<ChatMessage> {
        if (messages.isEmpty()) return emptyList()
        if (estimateTokenCount(messages) <= maxTokens) return messages

        val system = messages.filter { it.role == ChatMessage.Role.SYSTEM }
        val others = messages.filter { it.role != ChatMessage.Role.SYSTEM }
        val budget = maxTokens - estimateTokenCount(system)

        if (budget <= 0) return system.take(1)

        val fitting = mutableListOf<ChatMessage>()
        var used = 0
        for (msg in others.reversed()) {
            val tokens = estimateMsg(msg)
            if (used + tokens > budget) break
            fitting.add(0, msg)
            used += tokens
        }
        return system + fitting
    }

    override fun estimateTokenCount(messages: List<ChatMessage>): Int = messages.sumOf { estimateMsg(it) }

    private fun estimateMsg(msg: ChatMessage): Int = (msg.content?.length ?: 0) / charsPerToken + messageOverhead
}
