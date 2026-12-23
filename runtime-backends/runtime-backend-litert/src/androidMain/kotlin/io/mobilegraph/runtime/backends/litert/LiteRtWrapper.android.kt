package io.mobilegraph.runtime.backends.litert

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.backends.GenerationToken
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.common.platformLogger
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onCompletion
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

internal actual class LiteRtWrapper actual constructor() {
    private val logger = platformLogger()
    private val lock = Any()

    @Volatile
    private var engine: Engine? = null

    @Volatile
    private var activeConversation: Conversation? = null

    @Volatile
    private var accelerationName: String = "CPU"

    private val isCancelled = AtomicBoolean(false)

    actual fun loadModel(
        modelPath: String,
        config: BackendConfig,
    ) {
        if (modelPath.isBlank()) {
            logger.e(TAG) { "Cannot load LiteRT-LM model: path is blank" }
            throw RuntimeException.ModelLoadFailed(
                modelId = modelPath,
                message = "Cannot load LiteRT-LM model: path is blank",
            )
        }

        val modelFile = File(modelPath)
        if (!modelFile.exists() || !modelFile.isFile) {
            logger.e(TAG) { "LiteRT-LM model file not found: $modelPath" }
            throw RuntimeException.ModelLoadFailed(
                modelId = modelPath,
                message = "LiteRT-LM model file not found: $modelPath",
            )
        }

        unloadModel()

        val selectedBackend = resolveBackend(config)
        val cacheDir = config.extras[EXTRA_CACHE_DIR]?.takeIf { it.isNotBlank() }

        val engineConfig = EngineConfig(
            modelPath = modelFile.absolutePath,
            backend = selectedBackend,
            maxNumTokens = config.contextLength.takeIf { it > 0 },
            cacheDir = cacheDir,
        )

        synchronized(lock) {
            try {
                logger.i(TAG) {
                    "Initializing LiteRT-LM Engine (model=${modelFile.absolutePath}, backend=$accelerationName, maxNumTokens=${config.contextLength})"
                }
                val newEngine = Engine(engineConfig)
                newEngine.initialize()
                engine = newEngine
                logger.i(TAG) { "LiteRT-LM Engine initialized successfully on $accelerationName" }
            } catch (e: Throwable) {
                engine = null
                val detail = e.message?.takeIf { it.isNotBlank() } ?: e::class.simpleName ?: "Unknown error"
                logger.e(TAG, e) { "Failed to initialize LiteRT-LM Engine for $modelPath on $accelerationName: $detail" }
                throw RuntimeException.ModelLoadFailed(
                    modelId = modelPath,
                    cause = e,
                    message = "Failed to load LiteRT-LM model ($modelPath) on $accelerationName: $detail",
                )
            }
        }
    }

    actual fun unloadModel() {
        synchronized(lock) {
            cancelActiveConversationLocked()
            val currentEngine = engine
            engine = null
            if (currentEngine != null) {
                try {
                    currentEngine.close()
                    logger.i(TAG) { "LiteRT-LM Engine closed" }
                } catch (e: Throwable) {
                    logger.e(TAG, e) { "Error closing LiteRT-LM Engine" }
                }
            }
        }
    }

    actual fun generate(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): String {
        val currentEngine = synchronized(lock) { engine }
            ?: throw RuntimeException.NoModelLoaded()

        isCancelled.set(false)
        val (conversationConfig, promptText) = buildConversationInput(messages, params)
        val conversation = currentEngine.createConversation(conversationConfig)

        synchronized(lock) {
            activeConversation = conversation
        }

        return try {
            val response = conversation.sendMessage(promptText)
            response.toString()
        } finally {
            synchronized(lock) {
                if (activeConversation === conversation) {
                    activeConversation = null
                }
            }
            closeQuietly(conversation)
        }
    }

    actual fun generateStream(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): Flow<GenerationToken> = flow {
        val currentEngine = synchronized(lock) { engine }
            ?: throw RuntimeException.NoModelLoaded()

        isCancelled.set(false)
        val (conversationConfig, promptText) = buildConversationInput(messages, params)
        val conversation = currentEngine.createConversation(conversationConfig)

        synchronized(lock) {
            activeConversation = conversation
        }

        try {
            conversation.sendMessageStream(promptText)
                .catch { error ->
                    if (!isCancelled.get()) {
                        throw error
                    }
                }
                .onCompletion { cause ->
                    if (cause == null && !isCancelled.get()) {
                        emit(GenerationToken(text = "", isLast = true, finishReason = "stop"))
                    }
                }
                .collect { messageChunk ->
                    if (!isCancelled.get()) {
                        val text = messageChunk.toString()
                        if (text.isNotEmpty()) {
                            emit(GenerationToken(text = text, isLast = false))
                        }
                    }
                }
        } finally {
            synchronized(lock) {
                if (activeConversation === conversation) {
                    activeConversation = null
                }
            }
            closeQuietly(conversation)
        }
    }.flowOn(Dispatchers.IO)

    actual fun cancel() {
        isCancelled.set(true)
        synchronized(lock) {
            cancelActiveConversationLocked()
        }
    }

    actual fun activeAcceleration(): String = accelerationName

    private fun resolveBackend(config: BackendConfig): Backend = when {
        config.useNpu -> {
            accelerationName = "NPU"
            val nativeLibDir = config.extras[EXTRA_NPU_NATIVE_LIB_DIR]
            if (!nativeLibDir.isNullOrBlank()) {
                Backend.NPU(nativeLibraryDir = nativeLibDir)
            } else {
                Backend.NPU()
            }
        }
        config.useGpu -> {
            accelerationName = "GPU"
            Backend.GPU()
        }
        else -> {
            accelerationName = "CPU"
            Backend.CPU(threadCount = config.threadCount.takeIf { it > 0 })
        }
    }

    private fun buildConversationInput(
        messages: List<ChatMessage>,
        params: GenerationParams,
    ): Pair<ConversationConfig, String> {
        val systemText = messages
            .filter { it.role == ChatMessage.Role.SYSTEM }
            .mapNotNull { it.content }
            .joinToString("\n")
            .takeIf { it.isNotBlank() }

        val nonSystemMessages = messages.filter { it.role != ChatMessage.Role.SYSTEM }
        val lastUserIndex = nonSystemMessages.indexOfLast { it.role == ChatMessage.Role.USER }

        val (historyMessages, promptText) = if (lastUserIndex >= 0) {
            val history = nonSystemMessages.subList(0, lastUserIndex)
            val prompt = nonSystemMessages.subList(lastUserIndex, nonSystemMessages.size)
                .mapNotNull { it.content }
                .joinToString("\n")
            history to prompt
        } else {
            emptyList<ChatMessage>() to (nonSystemMessages.lastOrNull()?.content ?: "")
        }

        val initialMessages = historyMessages.mapNotNull { msg ->
            val content = msg.content ?: return@mapNotNull null
            when (msg.role) {
                ChatMessage.Role.SYSTEM -> Message.system(content)
                ChatMessage.Role.USER -> Message.user(content)
                ChatMessage.Role.ASSISTANT -> Message.model(content)
                ChatMessage.Role.TOOL -> Message.tool(Contents.of(content))
            }
        }

        val samplerConfig = SamplerConfig(
            topK = params.topK.coerceAtLeast(1),
            topP = params.topP.coerceIn(0.0, 1.0),
            temperature = params.temperature.coerceAtLeast(0.0),
            seed = params.seed ?: 0,
        )

        val conversationConfig = ConversationConfig(
            systemInstruction = systemText?.let { Contents.of(it) },
            initialMessages = initialMessages,
            samplerConfig = samplerConfig,
            maxOutputToken = params.maxTokens.takeIf { it > 0 },
        )

        return conversationConfig to promptText
    }

    private fun cancelActiveConversationLocked() {
        val conversation = activeConversation ?: return
        activeConversation = null
        try {
            if (conversation.isAlive) {
                conversation.cancelProcess()
            }
        } catch (e: Throwable) {
            logger.e(TAG, e) { "Error cancelling LiteRT-LM conversation" }
        }
        closeQuietly(conversation)
    }

    private fun closeQuietly(conversation: Conversation) {
        try {
            conversation.close()
        } catch (e: Throwable) {
            logger.e(TAG, e) { "Error closing LiteRT-LM conversation" }
        }
    }

    private companion object {
        const val TAG = "LiteRtWrapper"
        const val EXTRA_CACHE_DIR = "cacheDir"
        const val EXTRA_NPU_NATIVE_LIB_DIR = "npuNativeLibraryDir"
    }
}
