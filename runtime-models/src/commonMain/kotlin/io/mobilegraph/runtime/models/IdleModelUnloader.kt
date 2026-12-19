package io.mobilegraph.runtime.models

import io.mobilegraph.runtime.common.RuntimeLogger
import io.mobilegraph.runtime.common.platformLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Manages reference counting and automatic unloading for idle models.
 *
 * Prevents premature unloading while active client requests are in-flight,
 * and automatically frees model RAM after [idleTimeoutMs] of inactivity.
 */
public class IdleModelUnloader(
    private val scope: CoroutineScope,
    private val idleTimeoutMs: Long = 5 * 60 * 1000L,
    private val logger: RuntimeLogger = platformLogger(),
    private val onUnloadTimeout: suspend () -> Unit,
) {
    private val mutex = Mutex()
    private var activeRequestCount: Int = 0
    private var timerJob: Job? = null

    /**
     * Returns the number of currently active in-flight requests.
     */
    public suspend fun activeRequests(): Int = mutex.withLock { activeRequestCount }

    /**
     * Called when a client starts an inference request.
     * Increments active request reference count and cancels any pending idle timer.
     */
    public suspend fun onRequestStarted(): Unit = mutex.withLock {
        activeRequestCount++
        if (timerJob != null) {
            logger.d(TAG) { "Cancelled idle countdown timer (activeRequests = $activeRequestCount)" }
            timerJob?.cancel()
            timerJob = null
        } else {
            logger.d(TAG) { "Request started (activeRequests = $activeRequestCount)" }
        }
    }

    /**
     * Called when an inference request finishes or is cancelled.
     * Decrements reference count and starts the idle countdown timer if count hits zero.
     */
    public suspend fun onRequestFinished(): Unit = mutex.withLock {
        activeRequestCount = (activeRequestCount - 1).coerceAtLeast(0)
        logger.d(TAG) { "Request finished (activeRequests = $activeRequestCount)" }
        if (activeRequestCount == 0 && idleTimeoutMs > 0) {
            timerJob?.cancel()
            logger.i(TAG) { "Starting idle countdown timer ($idleTimeoutMs ms)" }
            timerJob = scope.launch {
                delay(idleTimeoutMs)
                mutex.withLock {
                    if (activeRequestCount == 0) {
                        logger.i(TAG) { "Idle timeout reached ($idleTimeoutMs ms). Triggering automatic model unload." }
                        onUnloadTimeout()
                    }
                }
            }
        }
    }

    /**
     * Forces immediate reset of timer and active request count.
     */
    public suspend fun reset(): Unit = mutex.withLock {
        timerJob?.cancel()
        timerJob = null
        activeRequestCount = 0
    }

    private companion object {
        const val TAG = "IdleModelUnloader"
    }
}
