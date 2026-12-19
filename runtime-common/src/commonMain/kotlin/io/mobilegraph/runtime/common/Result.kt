package io.mobilegraph.runtime.common

/**
 * A discriminated result type for operations that may succeed or fail.
 *
 * Prefer this over Kotlin's built-in [Result] when you need to carry
 * domain-specific error information through [RuntimeException].
 *
 * Usage:
 * ```kotlin
 * val result: RuntimeResult<String> = RuntimeResult.success("hello")
 * result.fold(
 *     onSuccess = { println(it) },
 *     onFailure = { println(it.message) }
 * )
 * ```
 */
public sealed class RuntimeResult<out T> {

    /**
     * Represents a successful outcome with a [value].
     */
    public data class Success<out T>(val value: T) : RuntimeResult<T>()

    /**
     * Represents a failed outcome with an [error].
     */
    public data class Failure(val error: RuntimeException) : RuntimeResult<Nothing>()

    /**
     * Returns `true` if this is a [Success].
     */
    public val isSuccess: Boolean get() = this is Success

    /**
     * Returns `true` if this is a [Failure].
     */
    public val isFailure: Boolean get() = this is Failure

    /**
     * Returns the value if [Success], or `null` if [Failure].
     */
    public fun getOrNull(): T? = when (this) {
        is Success -> value
        is Failure -> null
    }

    /**
     * Returns the error if [Failure], or `null` if [Success].
     */
    public fun errorOrNull(): RuntimeException? = when (this) {
        is Success -> null
        is Failure -> error
    }

    /**
     * Returns the value if [Success], or throws the error if [Failure].
     */
    public fun getOrThrow(): T = when (this) {
        is Success -> value
        is Failure -> throw error
    }

    /**
     * Returns the value if [Success], or the [default] if [Failure].
     */
    public fun getOrDefault(default: @UnsafeVariance T): T = when (this) {
        is Success -> value
        is Failure -> default
    }

    /**
     * Transforms the value if [Success], propagates [Failure] unchanged.
     */
    public inline fun <R> map(transform: (T) -> R): RuntimeResult<R> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
    }

    /**
     * Transforms the value if [Success] into another [RuntimeResult],
     * propagates [Failure] unchanged.
     */
    public inline fun <R> flatMap(transform: (T) -> RuntimeResult<R>): RuntimeResult<R> = when (this) {
        is Success -> transform(value)
        is Failure -> this
    }

    /**
     * Applies [onSuccess] or [onFailure] depending on the outcome.
     */
    public inline fun <R> fold(
        onSuccess: (T) -> R,
        onFailure: (RuntimeException) -> R,
    ): R = when (this) {
        is Success -> onSuccess(value)
        is Failure -> onFailure(error)
    }

    /**
     * Executes [action] if this is a [Success].
     */
    public inline fun onSuccess(action: (T) -> Unit): RuntimeResult<T> {
        if (this is Success) action(value)
        return this
    }

    /**
     * Executes [action] if this is a [Failure].
     */
    public inline fun onFailure(action: (RuntimeException) -> Unit): RuntimeResult<T> {
        if (this is Failure) action(error)
        return this
    }

    public companion object {
        /**
         * Creates a [Success] result.
         */
        public fun <T> success(value: T): RuntimeResult<T> = Success(value)

        /**
         * Creates a [Failure] result.
         */
        public fun <T> failure(error: RuntimeException): RuntimeResult<T> = Failure(error)
    }
}
