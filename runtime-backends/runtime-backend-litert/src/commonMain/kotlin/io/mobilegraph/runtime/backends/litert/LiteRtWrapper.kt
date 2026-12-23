package io.mobilegraph.runtime.backends.litert

import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.backends.GenerationToken
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.flow.Flow

internal expect class LiteRtWrapper() {
    fun loadModel(
        modelPath: String,
        config: BackendConfig,
    )

    fun unloadModel()

    fun generate(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): String

    fun generateStream(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): Flow<GenerationToken>

    fun cancel()

    fun activeAcceleration(): String
}
