package io.mobilegraph.runtime.models

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FileSystemModelRepositoryTest {

    @Test
    fun testQuantizationDetection() {
        assertEquals("Q4_K_M", QuantizationDetector.detect("gemma-2-2b-it.q4_k_m.gguf"))
        assertEquals("Q5_K_S", QuantizationDetector.detect("qwen2.5-1.5b-instruct-q5_k_s.gguf"))
        assertEquals("Q8_0", QuantizationDetector.detect("llama-3.2-1b-q8_0.gguf"))
        assertEquals("Q4_0", QuantizationDetector.detect("model-q4_0.gguf"))
        assertNull(QuantizationDetector.detect("model_without_quant.gguf"))
    }

    @Test
    fun testManualRegistrationAndDiscovery() = runTest {
        val repo = FileSystemModelRepository()
        assertTrue(repo.discoverModels().isEmpty())

        val descriptor = ModelDescriptor(
            id = "test-model",
            path = "/path/to/test-model.gguf",
            format = ModelFormat.GGUF,
            sizeBytes = 1000L,
            quantization = "Q4_K_M",
        )

        repo.registerModel(descriptor)

        val models = repo.discoverModels()
        assertEquals(1, models.size)
        assertEquals("test-model", models[0].id)

        val found = repo.findModel("test-model")
        assertNotNull(found)
        assertEquals("/path/to/test-model.gguf", found.path)

        repo.unregisterModel("test-model")
        assertTrue(repo.discoverModels().isEmpty())
    }

    @Test
    fun testDirectoryManagement() {
        val repo = FileSystemModelRepository(listOf("/path/one"))
        assertEquals(1, repo.searchDirectories().size)

        repo.addSearchDirectory("/path/two")
        assertEquals(2, repo.searchDirectories().size)

        repo.clear()
        assertTrue(repo.searchDirectories().isEmpty())
    }
}
