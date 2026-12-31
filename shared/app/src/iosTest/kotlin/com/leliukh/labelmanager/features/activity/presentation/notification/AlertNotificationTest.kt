package com.leliukh.labelmanager.features.activity.presentation.notification

import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import com.leliukh.labelmanager.features.activity.domain.repository.testEvent
import com.leliukh.labelmanager.features.activity.presentation.models.OpenedAlert
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class AlertNotificationTest {

    private val favorite = content(ActivityType.FavoriteListed)
    private val sale = content(ActivityType.ArtistSold)

    @Test
    fun `the notification says what the alert says`() {
        assertEquals("title", favorite.title)
        assertEquals("text", favorite.body)
    }

    @Test
    fun `favorites and sales are grouped apart`() {
        assertNotEquals(favorite.threadIdentifier, sale.threadIdentifier)
    }

    @Test
    fun `every kind of favorite event pops up while the app is open`() {
        ActivityType.entries.filter { it.isAboutFavorite }.forEach { type ->
            assertEquals(
                UNNotificationPresentationOptionBanner or
                    UNNotificationPresentationOptionList or
                    UNNotificationPresentationOptionSound,
                content(type).foregroundPresentation(),
                "$type",
            )
        }
    }

    @Test
    fun `a sale is heard but does not pop up while the app is open`() {
        assertEquals(
            UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound,
            sale.foregroundPresentation(),
        )
    }

    @Test
    fun `a tap on every kind of favorite event opens its artist`() {
        ActivityType.entries.filter { it.isAboutFavorite }.forEach { type ->
            assertEquals(OpenedAlert(eventId = "e1", artistId = "artist-e1"), content(type).toOpenedAlert(), "$type")
        }
    }

    @Test
    fun `a tap on a sale only opens the app`() {
        assertNull(sale.toOpenedAlert())
    }

    private fun content(type: ActivityType) =
        notificationContent(testEvent("e1", type), AlertText(title = "title", text = "text"))
}
