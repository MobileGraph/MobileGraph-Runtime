package io.mobilegraph.runtime.common

import kotlin.jvm.JvmInline

/**
 * Represents a byte size with human-readable formatting.
 *
 * This is a value class, meaning it has zero overhead at runtime —
 * the JVM just sees a `Long`.
 *
 * Usage:
 * ```kotlin
 * val modelSize = ByteSize.ofGigabytes(4)
 * println(modelSize) // "4.00 GB"
 * println(modelSize.bytes) // 4294967296
 * ```
 */
@JvmInline
public value class ByteSize(
    public val bytes: Long,
) : Comparable<ByteSize> {
    /** Size in kilobytes (1 KB = 1024 bytes). */
    public val kilobytes: Double get() = bytes / 1024.0

    /** Size in megabytes (1 MB = 1024 KB). */
    public val megabytes: Double get() = bytes / (1024.0 * 1024.0)

    /** Size in gigabytes (1 GB = 1024 MB). */
    public val gigabytes: Double get() = bytes / (1024.0 * 1024.0 * 1024.0)

    override fun compareTo(other: ByteSize): Int = bytes.compareTo(other.bytes)

    override fun toString(): String = when {
        bytes >= GB -> "${formatTwoDecimals(gigabytes)} GB"
        bytes >= MB -> "${formatTwoDecimals(megabytes)} MB"
        bytes >= KB -> "${formatTwoDecimals(kilobytes)} KB"
        else -> "$bytes B"
    }

    private fun formatTwoDecimals(value: Double): String {
        val rounded = (value * 100.0).toLong()
        val intPart = rounded / 100
        val fracPart = (rounded % 100).let { if (it < 0) -it else it }
        val fracStr = if (fracPart < 10) "0$fracPart" else "$fracPart"
        return "$intPart.$fracStr"
    }

    public operator fun plus(other: ByteSize): ByteSize = ByteSize(bytes + other.bytes)

    public operator fun minus(other: ByteSize): ByteSize = ByteSize(bytes - other.bytes)

    public companion object {
        private const val KB = 1024L
        private const val MB = KB * 1024
        private const val GB = MB * 1024

        public val ZERO: ByteSize = ByteSize(0)

        public fun ofKilobytes(kb: Long): ByteSize = ByteSize(kb * KB)

        public fun ofMegabytes(mb: Long): ByteSize = ByteSize(mb * MB)

        public fun ofGigabytes(gb: Long): ByteSize = ByteSize(gb * GB)
    }
}
