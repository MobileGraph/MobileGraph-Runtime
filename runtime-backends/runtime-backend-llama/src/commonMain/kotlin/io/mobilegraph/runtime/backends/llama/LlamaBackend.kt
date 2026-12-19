package io.mobilegraph.runtime.backends.llama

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
import kotlinx.coroutines.flow.flow

public class LlamaBackend(
    private val logger: RuntimeLogger = platformLogger(),
) : InferenceBackend {
    private val nativeWrapper = LlamaNativeWrapper()
    private var isLoaded = false
    private var activeTemplateName: String? = null

    override val info: BackendInfo = BackendInfo(
        name = "llama.cpp",
        displayName = "Llama.cpp Backend",
        version = "1.0.0",
        capabilities = setOf(
            BackendCapability.CHAT_COMPLETION,
            BackendCapability.STREAMING,
            BackendCapability.EMBEDDING,
        ),
    )

    override suspend fun loadModel(modelPath: String, config: BackendConfig) {
        activeTemplateName = config.extras["template"]
        logger.i(TAG) { "Loading Llama model: $modelPath (contextSize=${config.contextLength}, threads=${config.threadCount}, gpu=${config.useGpu}, gpuLayers=${config.gpuLayers})" }

        val success = nativeWrapper.loadModel(
            modelPath = modelPath,
            contextSize = config.contextLength,
            threads = config.threadCount,
            useGpu = config.useGpu,
            gpuLayers = config.gpuLayers,
        )
        if (!success) {
            logger.e(TAG) { "Failed to load model from path: $modelPath" }
            throw RuntimeException.ModelLoadFailed(modelPath)
        }
        isLoaded = true
        logger.i(TAG) { "Successfully loaded Llama model at $modelPath" }
    }

    override suspend fun unloadModel() {
        logger.i(TAG) { "Unloading Llama model" }
        nativeWrapper.unloadModel()
        isLoaded = false
        logger.i(TAG) { "Llama model unloaded successfully" }
    }

    override fun isModelLoaded(): Boolean = isLoaded

    override suspend fun generate(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): GenerationResult {
        val formatter = PromptFormatter.create(activeTemplateName)
        val prompt = formatter.format(messages)
        logger.i(TAG) { "Generating non-streaming response for prompt length: ${prompt.length}" }
        val startTime = SystemClock.now().toEpochMilliseconds()

        val text = nativeWrapper.generate(prompt, params)
        val duration = SystemClock.now().toEpochMilliseconds() - startTime

        logger.i(TAG) { "Generation complete in ${duration}ms" }
        return GenerationResult(
            text = text,
            promptTokens = 0,
            completionTokens = 0,
            generationTimeMs = duration,
        )
    }

    override fun generateStream(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): Flow<GenerationToken> = flow {
        val formatter = PromptFormatter.create(activeTemplateName)
        val prompt = formatter.format(messages)
        logger.i(TAG) { "Starting streaming token generation for prompt length: ${prompt.length}" }

        nativeWrapper.generateStream(prompt, params).collect { token ->
            emit(GenerationToken(token, false))
        }
        emit(GenerationToken("", true))
        logger.i(TAG) { "Streaming token generation finished" }
    }

    override suspend fun embeddings(texts: List<String>): List<FloatArray> {
        if (!isLoaded) throw RuntimeException.NoModelLoaded()
        logger.i(TAG) { "Extracting vector embeddings for ${texts.size} text inputs" }
        return texts.map { text ->
            nativeWrapper.embeddings(text)
        }
    }

    override suspend fun cancel() {
        logger.i(TAG) { "Cancelling in-progress generation" }
        nativeWrapper.cancel()
    }

    override fun health(): BackendHealth = BackendHealth(
        isHealthy = true,
        modelLoaded = isLoaded,
        details = mapOf("status" to if (isLoaded) "Ready" else "No model loaded"),
    )

    private companion object {
        const val TAG = "LlamaBackend"
    }
}
