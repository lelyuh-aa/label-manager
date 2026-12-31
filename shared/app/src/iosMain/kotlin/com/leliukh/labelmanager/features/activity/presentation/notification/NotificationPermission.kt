package com.leliukh.labelmanager.features.activity.presentation.notification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.leliukh.labelmanager.core.app.logToSystem
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter

/**
 * Asks for the notification permission once the signed-in home is shown, so alerts can be posted and the
 * icon can show the number of unread events. iOS shows its question only the first time and remembers the
 * answer; later it is changed in the Settings app.
 */
@Composable
internal fun RequestNotificationPermission() {
    LaunchedEffect(Unit) {
        UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge,
        ) { _, error ->
            if (error != null) {
                logToSystem("Label Manager: notification permission: ${error.localizedDescription}")
            }
        }
    }
}
