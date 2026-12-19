package io.mobilegraph.runtime.models

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModelManagerAndRepositoryTest {
    @Test
    fun testDefaultModelManagerLifecycle() = runTest {
        val manager = DefaultModelManager()

        assertEquals(ModelState.Idle, manager.modelState.value)
        assertFalse(manager.isModelReady())
        assertNull(manager.activeModel())

        val model1 =
            ModelDescriptor(
                id = "model-1",
                path = "/models/model1.gguf",
                format = ModelFormat.GGUF,
                sizeBytes = 1024L * 1024L * 1024L,
            )

        val loadResult = manager.loadModel(model1)
        assertTrue(loadResult.isSuccess)
        assertTrue(manager.isModelReady())
        assertEquals("model-1", manager.activeModel()?.id)
        assertTrue(manager.modelState.value is ModelState.Ready)

        val unloadResult = manager.unloadModel()
        assertTrue(unloadResult.isSuccess)
        assertFalse(manager.isModelReady())
        assertEquals(ModelState.Idle, manager.modelState.value)
    }

    @Test
    fun testInMemoryModelRepository() = runTest {
        val repo = InMemoryModelRepository()

        repo.addSearchDirectory("/models")
        assertEquals(listOf("/models"), repo.searchDirectories())

        val desc =
            ModelDescriptor(
                id = "test-model",
                path = "/models/test.gguf",
                format = ModelFormat.GGUF,
                sizeBytes = 2048L,
            )

        repo.registerModel(desc)
        assertEquals(1, repo.discoverModels().size)
        assertEquals(desc, repo.findModel("test-model"))

        repo.unregisterModel("test-model")
        assertNull(repo.findModel("test-model"))
    }
}
