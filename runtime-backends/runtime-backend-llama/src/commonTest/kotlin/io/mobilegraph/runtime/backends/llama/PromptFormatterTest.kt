package io.mobilegraph.runtime.backends.llama

import io.mobilegraph.runtime.core.domain.ChatMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PromptFormatterTest {
    @Test
    fun testChatMLFormatter() {
        val formatter = PromptFormatter.create("chatml")
        val messages =
            listOf(
                ChatMessage(role = ChatMessage.Role.USER, content = "Hello!"),
                ChatMessage(role = ChatMessage.Role.ASSISTANT, content = "Hi there!"),
            )

        val result = formatter.format(messages)

        assertTrue(result.contains("<|im_start|>user\nHello!<|im_end|>"))
        assertTrue(result.contains("<|im_start|>assistant\nHi there!<|im_end|>"))
        assertTrue(result.endsWith("<|im_start|>assistant\n"))
    }

    @Test
    fun testLlama3Formatter() {
        val formatter = PromptFormatter.create("llama3")
        val messages =
            listOf(
                ChatMessage(role = ChatMessage.Role.USER, content = "Explain AI."),
            )

        val result = formatter.format(messages)

        assertTrue(result.startsWith("<|begin_of_text|>"))
        assertTrue(result.contains("<|start_header_id|>user<|end_header_id|>\n\nExplain AI.<|eot_id|>"))
        assertTrue(result.endsWith("<|start_header_id|>assistant<|end_header_id|>\n\n"))
    }

    @Test
    fun testDefaultFallbackToChatML() {
        val formatterNull = PromptFormatter.create(null)
        val formatterUnknown = PromptFormatter.create("unknown_template")

        val messages = listOf(ChatMessage(role = ChatMessage.Role.USER, content = "Test"))

        assertEquals(formatterNull.format(messages), formatterUnknown.format(messages))
        assertTrue(formatterNull.format(messages).contains("<|im_start|>user\nTest<|im_end|>"))
    }
}
