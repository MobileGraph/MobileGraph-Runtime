package io.mobilegraph.runtime.backends.litert

import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.backends.GenerationToken
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal actual class LiteRtWrapper actual constructor() {

    actual fun loadModel(
        modelPath: String,
        config: BackendConfig,
    ): Unit = throw RuntimeException.ModelLoadFailed(
        modelId = modelPath,
        message = "LiteRT-LM native engine is not yet available on iOS",
    )

    actual fun unloadModel() {
    }

    actual fun generate(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): String = throw RuntimeException.UnsupportedCapability("LiteRT-LM native engine is not yet available on iOS")

    actual fun generateStream(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): Flow<GenerationToken> = flow {
        throw RuntimeException.UnsupportedCapability("LiteRT-LM native engine is not yet available on iOS")
    }

    actual fun cancel() {
    }

    actual fun activeAcceleration(): String = "UNSUPPORTED"
}
