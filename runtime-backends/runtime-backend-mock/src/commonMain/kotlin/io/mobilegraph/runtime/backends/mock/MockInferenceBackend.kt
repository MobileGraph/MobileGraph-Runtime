package io.mobilegraph.runtime.backends.mock

import io.mobilegraph.runtime.backends.*
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Mock inference backend for testing and development.
 *
 * Returns canned responses without requiring a real AI model.
 * Supports both streaming and non-streaming generation.
 *
 * This allows the full runtime stack (HTTP server, API layer,
 * request queue, etc.) to be tested end-to-end.
 */
public class MockInferenceBackend(
    /** Simulated delay per token in milliseconds. */
    private val tokenDelayMs: Long = 50L,
    /** The canned response to return for chat completions. */
    private val defaultResponse: String = "Hello! I'm a mock AI assistant running locally on your device via MobileGraph Runtime. I can respond to messages but I'm not a real AI model — I'm a testing backend that returns pre-configured responses.",
) : InferenceBackend {

    private var modelLoaded = false
    private var loadedModelPath: String? = null
    private var cancelled = false

    override val info: BackendInfo = BackendInfo(
        name = "mock",
        displayName = "Mock Backend",
        version = "1.0.0",
        capabilities = setOf(
            BackendCapability.CHAT_COMPLETION,
            BackendCapability.EMBEDDING,
            BackendCapability.STREAMING,
        ),
        supportedFormats = setOf("*"),
    )

    override suspend fun loadModel(modelPath: String, config: BackendConfig) {
        delay(100) // Simulate loading time
        modelLoaded = true
        loadedModelPath = modelPath
    }

    override suspend fun unloadModel() {
        modelLoaded = false
        loadedModelPath = null
    }

    override fun isModelLoaded(): Boolean = modelLoaded

    override suspend fun generate(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): GenerationResult {
        if (!modelLoaded) throw RuntimeException.NoModelLoaded()

        cancelled = false
        val response = buildResponse(messages)
        val promptTokens = messages.sumOf { (it.content?.length ?: 0) / 4 }
        val completionTokens = response.length / 4

        // Simulate generation time
        delay(response.length * tokenDelayMs / 10)

        return GenerationResult(
            text = response,
            promptTokens = promptTokens.coerceAtLeast(1),
            completionTokens = completionTokens.coerceAtLeast(1),
            generationTimeMs = response.length * tokenDelayMs / 10,
        )
    }

    override fun generateStream(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): Flow<GenerationToken> = flow {
        if (!modelLoaded) throw RuntimeException.NoModelLoaded()

        cancelled = false
        val response = buildResponse(messages)
        val words = response.split(" ")

        for ((index, word) in words.withIndex()) {
            if (cancelled) {
                emit(GenerationToken(text = "", isLast = true, finishReason = "cancelled"))
                return@flow
            }

            val text = if (index == 0) word else " $word"
            val isLast = index == words.lastIndex

            emit(
                GenerationToken(
                    text = text,
                    isLast = isLast,
                    finishReason = if (isLast) "stop" else null,
                )
            )

            delay(tokenDelayMs)
        }
    }

    override suspend fun embeddings(texts: List<String>): List<FloatArray> {
        if (!modelLoaded) throw RuntimeException.NoModelLoaded()

        // Return deterministic fake embeddings based on text hash
        return texts.map { text ->
            FloatArray(384) { i ->
                val hash = text.hashCode()
                ((hash * (i + 1)) % 1000) / 1000.0f
            }
        }
    }

    override suspend fun cancel() {
        cancelled = true
    }

    override fun health(): BackendHealth {
        return BackendHealth(
            isHealthy = true,
            modelLoaded = modelLoaded,
            loadedModelId = loadedModelPath,
        )
    }

    private fun buildResponse(messages: List<ChatMessage>): String {
        val lastUserMessage = messages.lastOrNull { it.role == ChatMessage.Role.USER }
        return if (lastUserMessage != null) {
            "You said: \"${lastUserMessage.content}\". $defaultResponse"
        } else {
            defaultResponse
        }
    }
}
