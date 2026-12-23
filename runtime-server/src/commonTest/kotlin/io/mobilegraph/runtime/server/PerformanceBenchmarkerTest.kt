package io.mobilegraph.runtime.server

import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.backends.mock.MockInferenceBackend
import io.mobilegraph.runtime.common.ByteSize
import io.mobilegraph.runtime.common.SystemClock
import io.mobilegraph.runtime.core.service.PerformanceBenchmarker
import io.mobilegraph.runtime.models.DefaultModelManager
import io.mobilegraph.runtime.models.InMemoryModelRepository
import io.mobilegraph.runtime.models.ModelDescriptor
import io.mobilegraph.runtime.models.ModelFormat
import io.mobilegraph.runtime.server.impl.DefaultGenerationService
import io.mobilegraph.runtime.server.impl.DefaultMemoryManager
import io.mobilegraph.runtime.server.impl.DefaultModelService
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PerformanceBenchmarkerTest {

    @Test
    fun testBenchmarkExecutionWithMockBackend() = runTest {
        val mockBackend = MockInferenceBackend(tokenDelayMs = 0L)
        mockBackend.loadModel("mock-model", BackendConfig())

        val descriptor = ModelDescriptor(
            id = "mock-model",
            path = "mock://path",
            format = ModelFormat.GGUF,
            sizeBytes = 100 * 1024 * 1024L,
        )

        val repository = InMemoryModelRepository()
        repository.registerModel(descriptor)

        val modelManager = DefaultModelManager()
        modelManager.setActiveModel(descriptor)

        val modelService = DefaultModelService(
            modelManager = modelManager,
            modelRepository = repository,
            clock = SystemClock,
        )

        val generationService = DefaultGenerationService(
            backendProvider = { mockBackend },
            clock = SystemClock,
        )

        val memoryManager = DefaultMemoryManager(ByteSize.ofGigabytes(4))
        memoryManager.recordAllocation(ByteSize(100 * 1024 * 1024L))

        val benchmarker = PerformanceBenchmarker(
            generationService = generationService,
            memoryManager = memoryManager,
            modelService = modelService,
        )

        val report = benchmarker.runBenchmark(testPrompt = "Test prompt", maxTokens = 10)
        assertEquals("mock-model", report.modelId)
        assertTrue(report.totalTokens > 0)
        assertTrue(report.peakMemoryMb > 0.0)
    }
}
