package io.mobilegraph.runtime.core.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a chat message in the OpenAI API format.
 */
@Serializable
public data class ChatMessage(
    /** The role of the message author: system, user, assistant, or tool. */
    val role: Role,
    /** The content of the message. */
    val content: String? = null,
    /** The name of the author (optional, for multi-user scenarios). */
    val name: String? = null,
    /** Tool call ID this message is responding to (role=tool only). */
    @SerialName("tool_call_id")
    val toolCallId: String? = null,
) {
    /**
     * The role of a chat message author.
     */
    @Serializable
    public enum class Role {
        @SerialName("system")
        SYSTEM,

        @SerialName("user")
        USER,

        @SerialName("assistant")
        ASSISTANT,

        @SerialName("tool")
        TOOL,
    }
}
