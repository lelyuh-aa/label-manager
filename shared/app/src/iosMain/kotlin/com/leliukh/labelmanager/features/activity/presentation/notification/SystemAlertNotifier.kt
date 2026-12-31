package com.leliukh.labelmanager.features.activity.presentation.notification

import com.leliukh.labelmanager.core.app.logToSystem
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.repository.AlertNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSError
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

/**
 * Posts alerts as iOS notifications, one per event, at once and from the app itself. Their texts are
 * shared with Android, see [alertText].
 *
 * Nothing is posted while notifications are not permitted, or for events that are not announced. An
 * event whose notification is still in Notification Center is not posted again, so a repeated check
 * makes no second sound. [notify] returns when iOS has taken the notification: work in the background
 * may be suspended right after it.
 *
 * @param center the notification center of the app
 */
internal class SystemAlertNotifier(private val center: UNUserNotificationCenter) : AlertNotifier {

    override suspend fun notify(event: ActivityEvent) {
        if (!isPermitted() || isShown(event.id)) return
        val alert = withContext(Dispatchers.Main) { alertText(event) } ?: return
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = event.id,
            content = notificationContent(event, alert),
            trigger = null,
        )
        val failure = post(request)
        if (failure != null) logToSystem("Label Manager: alert not posted: ${failure.localizedDescription}")
    }

    override fun dismiss(eventId: String) {
        center.removeDeliveredNotificationsWithIdentifiers(listOf(eventId))
    }

    override fun dismissAll() {
        center.removeAllDeliveredNotifications()
    }

    /** Returns when iOS has the number. Without the permission iOS refuses it, which needs no handling. */
    override suspend fun showUnreadCount(count: Int): Unit = suspendCancellableCoroutine { continuation ->
        center.setBadgeCount(count.toLong()) { _ -> continuation.resume(Unit) }
    }

    private suspend fun isPermitted(): Boolean = suspendCancellableCoroutine { continuation ->
        center.getNotificationSettingsWithCompletionHandler { settings ->
            val status = settings?.authorizationStatus
            continuation.resume(
                status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional,
            )
        }
    }

    private suspend fun isShown(eventId: String): Boolean = suspendCancellableCoroutine { continuation ->
        center.getDeliveredNotificationsWithCompletionHandler { notifications ->
            continuation.resume(
                notifications.orEmpty().any { (it as? UNNotification)?.request?.identifier == eventId },
            )
        }
    }

    private suspend fun post(request: UNNotificationRequest): NSError? =
        suspendCancellableCoroutine { continuation ->
            center.addNotificationRequest(request) { error -> continuation.resume(error) }
        }
}
