package io.mobilegraph.runtime.backends.llama

import io.mobilegraph.runtime.backends.*
import io.mobilegraph.runtime.common.*
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

public class LlamaBackend : InferenceBackend {
    private val nativeWrapper = LlamaNativeWrapper()
    private var isLoaded = false
    private var activeTemplateName: String? = null
    
    override val info: BackendInfo = BackendInfo(
        name = "llama.cpp",
        displayName = "Llama.cpp Backend",
        version = "1.0.0",
        capabilities = setOf(
            BackendCapability.CHAT_COMPLETION,
            BackendCapability.STREAMING
        )
    )

    override suspend fun loadModel(modelPath: String, config: BackendConfig) {
        activeTemplateName = config.extras["template"]
        val success = nativeWrapper.loadModel(
            modelPath = modelPath,
            contextSize = config.contextLength,
            threads = config.threadCount,
            useGpu = config.useGpu,
            gpuLayers = config.gpuLayers
        )
        if (!success) {
            throw RuntimeException.ModelLoadFailed(modelPath)
        }
        isLoaded = true
    }

    override suspend fun unloadModel() {
        nativeWrapper.unloadModel()
        isLoaded = false
    }

    override fun isModelLoaded(): Boolean = isLoaded

    override suspend fun generate(
        messages: List<ChatMessage>,
        params: GenerationParams
    ): GenerationResult {
        val formatter = PromptFormatter.create(activeTemplateName)
        val prompt = formatter.format(messages)
        val startTime = SystemClock.now().toEpochMilliseconds()
        
        val text = nativeWrapper.generate(prompt, params)
        val duration = SystemClock.now().toEpochMilliseconds() - startTime
        
        return GenerationResult(
            text = text,
            promptTokens = 0,
            completionTokens = 0,
            generationTimeMs = duration
        )
    }

    override fun generateStream(
        messages: List<ChatMessage>,
        params: GenerationParams
    ): Flow<GenerationToken> = flow {
        val formatter = PromptFormatter.create(activeTemplateName)
        val prompt = formatter.format(messages)
        nativeWrapper.generateStream(prompt, params).collect { token ->
            emit(GenerationToken(token, false))
        }
        emit(GenerationToken("", true))
    }

    override suspend fun embeddings(texts: List<String>): List<FloatArray> {
        throw RuntimeException.UnsupportedCapability("embeddings")
    }

    override suspend fun cancel() {
        nativeWrapper.cancel()
    }

    override fun health(): BackendHealth = BackendHealth(
        isHealthy = true,
        modelLoaded = isLoaded,
        details = mapOf("status" to if (isLoaded) "Ready" else "No model loaded")
    )
}
