package io.mobilegraph.runtime.common

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant

/**
 * Abstraction over system clock for testability.
 *
 * Production code should inject [SystemClock].
 * Tests can inject a fixed or advancing clock.
 */
public interface RuntimeClock {

    /**
     * Returns the current instant.
     */
    public fun now(): Instant
}

/**
 * Default clock implementation backed by [kotlinx.datetime.Clock.System].
 */
public object SystemClock : RuntimeClock {
    override fun now(): Instant = Clock.System.now()
}
