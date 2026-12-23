package io.mobilegraph.runtime.backends

import io.mobilegraph.runtime.common.RuntimeLogger
import io.mobilegraph.runtime.common.platformLogger

/**
 * Manages NPU hardware delegation and enforces multi-tier hardware fallback.
 */
public class NpuHardwareManager(
    private val logger: RuntimeLogger = platformLogger(),
) {
    /**
     * Resolves the optimal hardware delegation configuration based on device hardware.
     *
     * @param requestedConfig initial backend configuration
     * @param isNpuAvailable whether native NPU driver is present on device
     * @return optimized [BackendConfig] with fallback applied if needed
     */
    public fun resolveConfig(
        requestedConfig: BackendConfig,
        isNpuAvailable: Boolean,
    ): BackendConfig {
        if (requestedConfig.useNpu) {
            if (isNpuAvailable) {
                logger.i(TAG) { "Deploying model to Tier 1: Dedicated NPU (${requestedConfig.npuDelegate})" }
                return requestedConfig
            } else {
                logger.w(TAG) { "NPU driver unavailable. Falling back to Tier 2: Vulkan GPU" }
                return requestedConfig.copy(
                    useNpu = false,
                    useGpu = true,
                )
            }
        }

        return requestedConfig
    }

    private companion object {
        const val TAG = "NpuHardwareManager"
    }
}
