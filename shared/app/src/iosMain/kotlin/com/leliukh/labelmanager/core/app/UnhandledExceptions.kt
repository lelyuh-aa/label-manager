package com.leliukh.labelmanager.core.app

import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ReportUnhandledExceptionHook
import kotlin.native.setUnhandledExceptionHook

/**
 * Writes the Kotlin stack trace of an exception nothing caught to the system log before the app
 * ends, as Android's log shows a crash.
 *
 * Kotlin/Native ends the app on such an exception, from a coroutine too, and that stays so: a crash
 * is not hidden. Without this, the trace goes only to the standard error, which neither the Console
 * app nor a device log shows; crash reports only have the native frames. A hook set before, e.g. by
 * a crash reporter, still runs afterwards.
 */
@OptIn(ExperimentalNativeApi::class)
internal fun logUnhandledExceptions() {
    var previous: ReportUnhandledExceptionHook? = null
    previous = setUnhandledExceptionHook { throwable ->
        logToSystem("Label Manager: uncaught Kotlin exception\n${throwable.stackTraceToString()}")
        previous?.invoke(throwable)
    }
}
