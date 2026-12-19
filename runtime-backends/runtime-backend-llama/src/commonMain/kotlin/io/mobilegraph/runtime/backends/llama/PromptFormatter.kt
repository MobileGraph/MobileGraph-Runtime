package io.mobilegraph.runtime.backends.llama

import io.mobilegraph.runtime.core.domain.ChatMessage

internal interface PromptFormatter {
    fun format(messages: List<ChatMessage>): String

    companion object {
        fun create(template: String? = null): PromptFormatter = when (template?.lowercase()) {
            "llama3" -> Llama3Formatter()
            "chatml" -> ChatMLFormatter()
            else -> ChatMLFormatter()
        }
    }
}

internal class ChatMLFormatter : PromptFormatter {
    override fun format(messages: List<ChatMessage>): String = buildString {
        messages.forEach { msg ->
            append("<|im_start|>${msg.role.name.lowercase()}\n${msg.content ?: ""}<|im_end|>\n")
        }
        append("<|im_start|>assistant\n")
    }
}

internal class Llama3Formatter : PromptFormatter {
    override fun format(messages: List<ChatMessage>): String = buildString {
        append("<|begin_of_text|>")
        messages.forEach { msg ->
            append("<|start_header_id|>${msg.role.name.lowercase()}<|end_header_id|>\n\n${msg.content ?: ""}<|eot_id|>")
        }
        append("<|start_header_id|>assistant<|end_header_id|>\n\n")
    }
}
