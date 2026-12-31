package com.leliukh.labelmanager.core.app

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.BackgroundTasks.BGAppRefreshTaskRequest
import platform.BackgroundTasks.BGTask
import platform.BackgroundTasks.BGTaskScheduler
import platform.Foundation.NSBundle
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSNotificationCenter
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.UIKit.UIApplicationDidEnterBackgroundNotification

/** Follows the bundle id in the task's identifier, which `Info.plist` has to list. */
private const val IDENTIFIER_SUFFIX = ".refresh"

/** The interval of Android's check. On iOS it is the earliest time; the system decides when to run. */
private const val EARLIEST_AFTER_SECONDS = 15 * 60.0

/**
 * The one background task of the app on iOS: it runs the [BackgroundCheck].
 *
 * iOS runs a task once per request, so the next one is requested whenever the app leaves the screen and
 * whenever the task runs. A new request replaces the waiting one. iOS decides when the task runs, e.g. by
 * how often the app is used, gives it about 30 seconds, and does not run it after the user has closed the
 * app in the app switcher.
 *
 * The simulator takes no requests, which is only logged.
 *
 * @param check the work
 */
internal class BackgroundTask(private val check: BackgroundCheck) {

    private val identifier = NSBundle.mainBundle.bundleIdentifier.orEmpty() + IDENTIFIER_SUFFIX

    /** Registers the task. iOS requires it before the app has finished launching, and only once. */
    fun start() {
        val isRegistered = BGTaskScheduler.sharedScheduler.registerForTaskWithIdentifier(
            identifier = identifier,
            usingQueue = null,
        ) { task -> if (task != null) run(task) }
        if (!isRegistered) {
            logToSystem("Label Manager: background task $identifier is not in Info.plist")
            return
        }
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIApplicationDidEnterBackgroundNotification,
            `object` = null,
            queue = null,
        ) { _ -> requestNext() }
    }

    private fun run(task: BGTask) {
        requestNext()
        val running = check.start(
            onFailure = { logToSystem("Label Manager: background check failed\n${it.stackTraceToString()}") },
            onFinished = { isComplete -> task.setTaskCompletedWithSuccess(isComplete) },
        )
        task.expirationHandler = { running.stop() }
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun requestNext() = memScoped {
        val request = BGAppRefreshTaskRequest(identifier).apply {
            earliestBeginDate = NSDate.dateWithTimeIntervalSinceNow(EARLIEST_AFTER_SECONDS)
        }
        val failure = alloc<ObjCObjectVar<NSError?>>()
        if (!BGTaskScheduler.sharedScheduler.submitTaskRequest(request, failure.ptr)) {
            logToSystem("Label Manager: background task not scheduled: ${failure.value?.localizedDescription}")
        }
    }
}
