package com.leliukh.labelmanager.core.app

import platform.Foundation.NSLog

/**
 * Writes [message] to the system log, which Xcode's console and the Console app show.
 *
 * The message is the format string itself, with its percent signs escaped. It must not be an argument
 * of a `"%@"` format: Kotlin/Native passes a [String] to a variadic C function as plain bytes, not as
 * an `NSString`, and the app crashes.
 */
internal fun logToSystem(message: String) {
    NSLog(message.replace("%", "%%"))
}
