package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.common.ByteSize
import io.mobilegraph.runtime.core.service.MemoryManager

/**
 * Default [MemoryManager] tracking allocations against a budget.
 */
internal class DefaultMemoryManager(
    private val budget: ByteSize = ByteSize.ofGigabytes(4),
) : MemoryManager {
    private var used: Long = 0L

    override fun totalMemory(): ByteSize = budget

    override fun availableMemory(): ByteSize = ByteSize(budget.bytes - used)

    override fun usedMemory(): ByteSize = ByteSize(used)

    override fun memoryBudget(): ByteSize = budget

    override fun wouldExceedBudget(modelSize: ByteSize): Boolean = (used + modelSize.bytes) > budget.bytes

    override fun recordAllocation(size: ByteSize) {
        used += size.bytes
    }

    override fun recordDeallocation(size: ByteSize) {
        used = (used - size.bytes).coerceAtLeast(0)
    }
}
