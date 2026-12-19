package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.core.service.RequestQueue
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock

/**
 * Default [RequestQueue] with semaphore-based backpressure and coroutine [Mutex] protection.
 */
internal class DefaultRequestQueue(
    private val maxQueueSize: Int = 32,
) : RequestQueue {
    private val semaphore = Semaphore(maxQueueSize)
    private val mutex = Mutex()
    private val active = mutableSetOf<String>()

    override suspend fun enqueue(requestId: String): Boolean {
        if (isFull()) return false
        semaphore.acquire()
        mutex.withLock { active.add(requestId) }
        return true
    }

    override suspend fun complete(requestId: String) {
        val removed = mutex.withLock { active.remove(requestId) }
        if (removed) semaphore.release()
    }

    override suspend fun cancel(requestId: String) = complete(requestId)

    override fun queueDepth(): Int = active.size

    override fun maxSize(): Int = maxQueueSize

    override fun isFull(): Boolean = queueDepth() >= maxQueueSize
}
