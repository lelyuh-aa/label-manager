package com.leliukh.labelmanager.features.activity.presentation.notification

import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.presentation.models.OpenedAlert
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationContent
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationSound

/** Groups the notifications about favorites in Notification Center. */
private const val FAVORITES_THREAD = "favorites"

/** Groups the notifications about sales of the user's artists. */
private const val SALES_THREAD = "sales"

private const val KEY_EVENT_ID = "alertEventId"
private const val KEY_ARTIST_ID = "alertArtistId"

/**
 * What iOS shows for an alert. Favorites and sales are grouped apart; iOS has no channels the user
 * could set apart, as Android has. One about a favorite carries what a tap opens, see [toOpenedAlert].
 *
 * @param event the event to announce
 * @param alert its texts
 */
internal fun notificationContent(event: ActivityEvent, alert: AlertText): UNMutableNotificationContent =
    UNMutableNotificationContent().apply {
        setTitle(alert.title)
        setBody(alert.text)
        setSound(UNNotificationSound.defaultSound)
        setThreadIdentifier(if (event.type.isAboutFavorite) FAVORITES_THREAD else SALES_THREAD)
        if (event.type.isAboutFavorite) {
            setUserInfo(mapOf<Any?, Any?>(KEY_EVENT_ID to event.id, KEY_ARTIST_ID to event.artistId))
        }
    }

/**
 * What a tap on this notification opens.
 *
 * @return the alert; null for a sale, which only opens the app
 */
internal fun UNNotificationContent.toOpenedAlert(): OpenedAlert? {
    return OpenedAlert(
        eventId = userInfo[KEY_EVENT_ID] as? String ?: return null,
        artistId = userInfo[KEY_ARTIST_ID] as? String ?: return null,
    )
}

/**
 * How iOS shows this notification while the app is open, when it would show nothing by itself. As with
 * Android's channels, favorites pop up on screen, while sales are heard and wait in Notification Center.
 */
internal fun UNNotificationContent.foregroundPresentation(): UNNotificationPresentationOptions {
    val quiet = UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound
    return if (threadIdentifier == FAVORITES_THREAD) quiet or UNNotificationPresentationOptionBanner else quiet
}
