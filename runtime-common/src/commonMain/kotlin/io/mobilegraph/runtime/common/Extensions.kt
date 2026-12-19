package io.mobilegraph.runtime.common

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * Extension utilities used throughout the runtime.
 */

/**
 * Wraps each element of a [Flow] into a [RuntimeResult.Success],
 * and catches any [RuntimeException] into [RuntimeResult.Failure].
 */
public fun <T> Flow<T>.asRuntimeResult(): Flow<RuntimeResult<T>> =
    map<T, RuntimeResult<T>> { RuntimeResult.success(it) }
        .catch { throwable ->
            if (throwable is RuntimeException) {
                emit(RuntimeResult.failure(throwable))
            } else {
                emit(
                    RuntimeResult.failure(
                        RuntimeException.InternalError(
                            cause = throwable,
                            message = throwable.message ?: "Unknown error",
                        )
                    )
                )
            }
        }

/**
 * Executes [block] and wraps the result in a [RuntimeResult].
 * Any [RuntimeException] is caught and returned as [RuntimeResult.Failure].
 * Any other exception is wrapped in [RuntimeException.InternalError].
 */
public inline fun <T> runCatchingRuntime(block: () -> T): RuntimeResult<T> =
    try {
        RuntimeResult.success(block())
    } catch (e: RuntimeException) {
        RuntimeResult.failure(e)
    } catch (e: Exception) {
        RuntimeResult.failure(
            RuntimeException.InternalError(cause = e, message = e.message ?: "Unknown error")
        )
    }

/**
 * Returns the current epoch time in seconds.
 * Utility for OpenAI API `created` fields.
 */
public fun RuntimeClock.epochSeconds(): Long =
    now().epochSeconds
