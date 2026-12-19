package io.mobilegraph.runtime.common

import platform.Foundation.NSLog

/**
 * iOS-specific logger that delegates to [NSLog].
 */
public class IOSLogger(
    override val minLevel: LogLevel = LogLevel.DEBUG,
) : RuntimeLogger {

    override fun log(
        tag: String,
        level: LogLevel,
        throwable: Throwable?,
        message: () -> String,
    ) {
        if (level < minLevel) return
        val prefix = "[${level.name}] [$tag]"
        NSLog("$prefix ${message()}")
        throwable?.let { NSLog("$prefix ${it.stackTraceToString()}") }
    }
}

public actual fun platformLogger(minLevel: LogLevel): RuntimeLogger = IOSLogger(minLevel)
