package io.mobilegraph.runtime.common

/**
 * Severity levels for runtime log messages.
 */
public enum class LogLevel {
    VERBOSE,
    DEBUG,
    INFO,
    WARN,
    ERROR,
}

/**
 * Platform-agnostic logging interface for the runtime.
 *
 * Implementations should delegate to platform-specific logging
 * (Logcat on Android, os_log on iOS, println for tests).
 */
public interface RuntimeLogger {
    /**
     * The minimum log level that will be emitted.
     * Messages below this level are silently discarded.
     */
    public val minLevel: LogLevel

    /**
     * Log a message at the given [level].
     *
     * @param tag a short identifier for the log source (typically a class name)
     * @param level the severity level
     * @param message a lambda producing the message (only invoked if level >= minLevel)
     * @param throwable an optional throwable to attach to the log entry
     */
    public fun log(
        tag: String,
        level: LogLevel,
        throwable: Throwable? = null,
        message: () -> String,
    )

    /** Convenience: log at [LogLevel.VERBOSE]. */
    public fun v(
        tag: String,
        message: () -> String,
    ): Unit = log(tag, LogLevel.VERBOSE, message = message)

    /** Convenience: log at [LogLevel.DEBUG]. */
    public fun d(
        tag: String,
        message: () -> String,
    ): Unit = log(tag, LogLevel.DEBUG, message = message)

    /** Convenience: log at [LogLevel.INFO]. */
    public fun i(
        tag: String,
        message: () -> String,
    ): Unit = log(tag, LogLevel.INFO, message = message)

    /** Convenience: log at [LogLevel.WARN]. */
    public fun w(
        tag: String,
        throwable: Throwable? = null,
        message: () -> String,
    ): Unit = log(tag, LogLevel.WARN, throwable, message)

    /** Convenience: log at [LogLevel.ERROR]. */
    public fun e(
        tag: String,
        throwable: Throwable? = null,
        message: () -> String,
    ): Unit = log(tag, LogLevel.ERROR, throwable, message)
}

/**
 * A simple [RuntimeLogger] that prints to stdout/stderr.
 * Used as the default logger and for testing.
 */
public class ConsoleLogger(
    override val minLevel: LogLevel = LogLevel.DEBUG,
) : RuntimeLogger {
    override fun log(
        tag: String,
        level: LogLevel,
        throwable: Throwable?,
        message: () -> String,
    ) {
        if (level < minLevel) return
        val prefix = "[${level.name.padEnd(7)}] [$tag]"
        val msg = "$prefix ${message()}"
        if (level >= LogLevel.ERROR) {
            println("ERROR: $msg")
        } else {
            println(msg)
        }
        throwable?.let { println("$prefix ${it.stackTraceToString()}") }
    }
}

/**
 * Expected platform-specific logger factory.
 *
 * On Android, this returns a Logcat-based logger.
 * On iOS, this returns an os_log-based logger.
 * The default (common) implementation returns a [ConsoleLogger].
 */
public expect fun platformLogger(minLevel: LogLevel = LogLevel.DEBUG): RuntimeLogger
