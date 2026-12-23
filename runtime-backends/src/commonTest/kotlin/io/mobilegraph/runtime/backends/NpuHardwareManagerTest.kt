package io.mobilegraph.runtime.backends

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NpuHardwareManagerTest {

    @Test
    fun testNpuResolutionWhenAvailable() {
        val manager = NpuHardwareManager()
        val config = BackendConfig(useNpu = true, npuDelegate = NpuDelegateType.NNAPI)

        val resolved = manager.resolveConfig(config, isNpuAvailable = true)
        assertTrue(resolved.useNpu)
        assertEquals(NpuDelegateType.NNAPI, resolved.npuDelegate)
    }

    @Test
    fun testFallbackToGpuWhenNpuUnavailable() {
        val manager = NpuHardwareManager()
        val config = BackendConfig(useNpu = true, useGpu = false)

        val resolved = manager.resolveConfig(config, isNpuAvailable = false)
        assertFalse(resolved.useNpu)
        assertTrue(resolved.useGpu)
    }
}
