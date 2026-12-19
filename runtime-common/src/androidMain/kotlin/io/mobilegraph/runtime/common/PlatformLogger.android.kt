package io.mobilegraph.runtime.common

import android.util.Log

/**
 * Android-specific logger that delegates to [android.util.Log] (Logcat).
 */
public class AndroidLogger(
    override val minLevel: LogLevel = LogLevel.DEBUG,
) : RuntimeLogger {

    override fun log(
        tag: String,
        level: LogLevel,
        throwable: Throwable?,
        message: () -> String,
    ) {
        if (level < minLevel) return
        val msg = message()
        when (level) {
            LogLevel.VERBOSE -> Log.v(tag, msg, throwable)
            LogLevel.DEBUG -> Log.d(tag, msg, throwable)
            LogLevel.INFO -> Log.i(tag, msg, throwable)
            LogLevel.WARN -> Log.w(tag, msg, throwable)
            LogLevel.ERROR -> Log.e(tag, msg, throwable)
        }
    }
}

public actual fun platformLogger(minLevel: LogLevel): RuntimeLogger = AndroidLogger(minLevel)
