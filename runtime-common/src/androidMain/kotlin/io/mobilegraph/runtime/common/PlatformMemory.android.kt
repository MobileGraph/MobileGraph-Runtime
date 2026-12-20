package io.mobilegraph.runtime.common

public actual fun getDeviceMemoryInfo(): DeviceMemoryInfo {
    val runtime = Runtime.getRuntime()
    val maxMemory = runtime.maxMemory()
    val totalMemory = runtime.totalMemory()
    val freeMemory = runtime.freeMemory()
    val allocFree = (maxMemory - (totalMemory - freeMemory)).coerceAtLeast(1024 * 1024L)

    return DeviceMemoryInfo(
        totalBytes = maxMemory,
        availableBytes = allocFree,
        thresholdBytes = ByteSize.ofMegabytes(200).bytes,
        isLowMemory = allocFree < ByteSize.ofMegabytes(200).bytes,
    )
}
