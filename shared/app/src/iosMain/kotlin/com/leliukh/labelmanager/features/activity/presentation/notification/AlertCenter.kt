package com.leliukh.labelmanager.features.activity.presentation.notification

import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationDefaultActionIdentifier
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject

/**
 * Answers what iOS asks the app about its notifications: how to show one while the app is open, and
 * what to do when one is tapped. iOS opens the app by itself, also when it was closed; a tap on one
 * about a favorite goes to [OpenedAlerts] as well.
 *
 * iOS does not keep the object it asks, so this class does, and it lives as long as the app.
 *
 * @param center the notification center of the app
 * @param openedAlerts takes the taps
 */
internal class AlertCenter(
    private val center: UNUserNotificationCenter,
    openedAlerts: OpenedAlerts,
) {

    private val delegate = Delegate(openedAlerts)

    /**
     * Starts answering. It must happen before the app has finished launching: otherwise iOS does not
     * report the tap that started the app.
     */
    fun start() {
        center.delegate = delegate
    }

    private class Delegate(private val openedAlerts: OpenedAlerts) :
        NSObject(),
        UNUserNotificationCenterDelegateProtocol {

        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            willPresentNotification: UNNotification,
            withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
        ) {
            withCompletionHandler(willPresentNotification.request.content.foregroundPresentation())
        }

        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            didReceiveNotificationResponse: UNNotificationResponse,
            withCompletionHandler: () -> Unit,
        ) {
            if (didReceiveNotificationResponse.actionIdentifier == UNNotificationDefaultActionIdentifier) {
                didReceiveNotificationResponse.notification.request.content.toOpenedAlert()
                    ?.let(openedAlerts::onOpened)
            }
            withCompletionHandler()
        }
    }
}
