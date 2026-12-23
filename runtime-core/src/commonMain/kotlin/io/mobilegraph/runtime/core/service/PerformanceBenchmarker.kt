package io.mobilegraph.runtime.core.service

import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.common.SystemClock
import io.mobilegraph.runtime.common.epochSeconds
import io.mobilegraph.runtime.core.domain.BenchmarkReport
import io.mobilegraph.runtime.core.domain.ChatCompletionRequest
import io.mobilegraph.runtime.core.domain.ChatMessage

/**
 * Automated diagnostic benchmarker for measuring mobile AI hardware performance.
 */
public class PerformanceBenchmarker(
    private val generationService: GenerationService,
    private val memoryManager: MemoryManager,
    private val modelService: ModelService,
) {
    /**
     * Executes a standardized benchmark run on the active model.
     *
     * @param testPrompt standardized prompt to evaluate
     * @param maxTokens number of tokens to generate
     * @return [BenchmarkReport] containing exact latency, TPS, and RAM metrics
     */
    public suspend fun runBenchmark(
        testPrompt: String = "Explain artificial intelligence and its applications in 100 words.",
        maxTokens: Int = 128,
    ): BenchmarkReport {
        val activeModelInfo = modelService.activeModel()
            ?: throw RuntimeException.NoModelLoaded()

        val request = ChatCompletionRequest(
            model = activeModelInfo.id,
            messages = listOf(ChatMessage(role = ChatMessage.Role.USER, content = testPrompt)),
            maxTokens = maxTokens,
            stream = true,
        )

        val startTime = SystemClock.now().toEpochMilliseconds()
        var firstTokenTime = 0L
        var tokenCount = 0

        generationService.completeStream(request).collect {
            val now = SystemClock.now().toEpochMilliseconds()
            if (tokenCount == 0) {
                firstTokenTime = now
            }
            tokenCount++
        }

        val endTime = SystemClock.now().toEpochMilliseconds()
        val totalDurationMs = endTime - startTime
        val decodeTimeMs = endTime - (if (firstTokenTime > 0) firstTokenTime else startTime)

        val ttftMs = if (firstTokenTime > 0) firstTokenTime - startTime else totalDurationMs
        val tps = if (decodeTimeMs > 0 && tokenCount > 1) {
            ((tokenCount - 1) * 1000.0) / decodeTimeMs
        } else {
            0.0
        }

        val usedRamMb = memoryManager.usedMemory().megabytes

        return BenchmarkReport(
            modelId = activeModelInfo.id,
            backendName = "llama.cpp",
            accelerator = "Vulkan GPU Delegate",
            ttftMs = ttftMs,
            tps = tps,
            totalTokens = tokenCount,
            durationMs = totalDurationMs,
            peakMemoryMb = usedRamMb,
            timestamp = SystemClock.epochSeconds(),
        )
    }
}
