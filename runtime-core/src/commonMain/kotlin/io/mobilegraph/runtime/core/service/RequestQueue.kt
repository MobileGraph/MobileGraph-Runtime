package io.mobilegraph.runtime.core.service

/**
 * Queue for processing inference requests with backpressure.
 *
 * Ensures the runtime doesn't accept more concurrent requests
 * than it can handle, providing fair ordering.
 */
public interface RequestQueue {

    /**
     * Submits a request to the queue.
     * Suspends if the queue is full.
     *
     * @param requestId unique request identifier
     * @return true if enqueued, false if rejected
     */
    public suspend fun enqueue(requestId: String): Boolean

    /**
     * Marks a request as completed, freeing its slot.
     */
    public suspend fun complete(requestId: String)

    /**
     * Cancels a queued or in-progress request.
     */
    public suspend fun cancel(requestId: String)

    /**
     * Returns the current queue depth.
     */
    public fun queueDepth(): Int

    /**
     * Returns the maximum queue size.
     */
    public fun maxSize(): Int

    /**
     * Returns true if the queue is full.
     */
    public fun isFull(): Boolean
}
