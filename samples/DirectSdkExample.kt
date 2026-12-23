package io.mobilegraph.runtime.samples

import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.backends.llama.LlamaBackend
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.runBlocking

/**
 * Sample: Direct In-Process Kotlin SDK Usage (No HTTP Server / No Network Port)
 *
 * Demonstrates using MobileGraph Runtime as an embedded Kotlin library
 * without running the Ktor HTTP server, providing zero-overhead, in-memory inference.
 */
fun main() = runBlocking {
    println("⚡ Initializing MobileGraph Runtime Direct SDK...")

    // 1. Instantiate backend engine directly in memory
    val backend = LlamaBackend()

    // 2. Load model directly from local disk path
    backend.loadModel(
        modelPath = "/sdcard/Download/qwen2.5-1.5b-instruct-q4_k_m.gguf",
        config = BackendConfig(
            threadCount = 6,
            contextLength = 2048,
            useGpu = true,
            gpuLayers = 32,
        ),
    )

    // 3. Prepare chat completion messages
    val messages = listOf(
        ChatMessage(
            role = ChatMessage.Role.USER,
            content = "Explain on-device AI in one short sentence.",
        ),
    )

    println("\n💬 Streaming response directly via Kotlin Flow:")

    // 4. Stream response tokens directly in Kotlin memory (Zero HTTP overhead!)
    backend.generateStream(messages, GenerationParams(temperature = 0.7)).collect { token ->
        print(token.text)
    }

    println("\n\n🧹 Unloading model from memory...")
    backend.unloadModel()
    println("✅ Done.")
}
