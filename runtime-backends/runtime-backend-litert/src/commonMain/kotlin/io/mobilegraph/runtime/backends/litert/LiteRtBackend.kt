package io.mobilegraph.runtime.backends.litert

import io.mobilegraph.runtime.backends.BackendCapability
import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.backends.BackendHealth
import io.mobilegraph.runtime.backends.BackendInfo
import io.mobilegraph.runtime.backends.GenerationResult
import io.mobilegraph.runtime.backends.GenerationToken
import io.mobilegraph.runtime.backends.InferenceBackend
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.common.RuntimeLogger
import io.mobilegraph.runtime.common.SystemClock
import io.mobilegraph.runtime.common.platformLogger
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.flow.Flow

public class LiteRtBackend(
    private val logger: RuntimeLogger = platformLogger(),
) : InferenceBackend {
    private val wrapper = LiteRtWrapper()
    private var isLoaded = false
    private var activeModelPath: String? = null

    override val info: BackendInfo = BackendInfo(
        name = "litert",
        displayName = "Google AI Edge LiteRT-LM Engine",
        version = "0.21.0",
        capabilities = setOf(
            BackendCapability.CHAT_COMPLETION,
            BackendCapability.STREAMING,
            BackendCapability.GPU_ACCELERATION,
        ),
    )

    override suspend fun loadModel(modelPath: String, config: BackendConfig) {
        logger.i(TAG) {
            "Loading LiteRT-LM model: $modelPath (contextLength=${config.contextLength}, threads=${config.threadCount}, gpu=${config.useGpu}, npu=${config.useNpu})"
        }
        try {
            wrapper.loadModel(modelPath = modelPath, config = config)
            isLoaded = true
            activeModelPath = modelPath
            logger.i(TAG) { "LiteRT-LM model loaded successfully on ${wrapper.activeAcceleration()}" }
        } catch (e: Throwable) {
            isLoaded = false
            activeModelPath = null
            throw e
        }
    }

    override suspend fun unloadModel() {
        logger.i(TAG) { "Unloading LiteRT-LM model" }
        wrapper.unloadModel()
        isLoaded = false
        activeModelPath = null
    }

    override fun isModelLoaded(): Boolean = isLoaded

    override suspend fun generate(messages: List<ChatMessage>, params: GenerationParams): GenerationResult {
        if (!isLoaded) throw RuntimeException.NoModelLoaded()
        val startTime = SystemClock.now().toEpochMilliseconds()
        val text = wrapper.generate(messages, params)
        val duration = SystemClock.now().toEpochMilliseconds() - startTime
        return GenerationResult(
            text = text,
            promptTokens = 0,
            completionTokens = 0,
            generationTimeMs = duration,
        )
    }

    override fun generateStream(messages: List<ChatMessage>, params: GenerationParams): Flow<GenerationToken> {
        if (!isLoaded) throw RuntimeException.NoModelLoaded()
        return wrapper.generateStream(messages, params)
    }

    override suspend fun embeddings(texts: List<String>): List<FloatArray> = throw RuntimeException.UnsupportedCapability("embeddings")

    override suspend fun cancel() {
        logger.i(TAG) { "Cancelling active LiteRT-LM generation" }
        wrapper.cancel()
    }

    override fun health(): BackendHealth = BackendHealth(
        isHealthy = true,
        modelLoaded = isLoaded,
        details = buildMap {
            put("engine", "Google AI Edge LiteRT-LM")
            put("acceleration", wrapper.activeAcceleration())
            activeModelPath?.let { put("modelPath", it) }
        },
    )

    private companion object {
        const val TAG = "LiteRtBackend"
    }
}
