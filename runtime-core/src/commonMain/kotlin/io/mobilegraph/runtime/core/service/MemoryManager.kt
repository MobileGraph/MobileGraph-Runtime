package io.mobilegraph.runtime.core.service

import io.mobilegraph.runtime.common.ByteSize

/**
 * Monitors device memory and enforces memory budgets.
 */
public interface MemoryManager {

    /**
     * Returns the total available device memory.
     */
    public fun totalMemory(): ByteSize

    /**
     * Returns the currently available (free) memory.
     */
    public fun availableMemory(): ByteSize

    /**
     * Returns the memory currently used by the runtime.
     */
    public fun usedMemory(): ByteSize

    /**
     * Returns the configured maximum memory budget.
     */
    public fun memoryBudget(): ByteSize

    /**
     * Returns true if loading a model of the given size
     * would exceed the memory budget.
     */
    public fun wouldExceedBudget(modelSize: ByteSize): Boolean

    /**
     * Records that memory has been allocated (e.g., model loaded).
     */
    public fun recordAllocation(size: ByteSize)

    /**
     * Records that memory has been freed (e.g., model unloaded).
     */
    public fun recordDeallocation(size: ByteSize)
}
