package com.leliukh.labelmanager.features.activity.presentation.notification

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import com.leliukh.labelmanager.features.activity.domain.repository.testEvent
import com.leliukh.labelmanager.features.activity.presentation.models.OpenedAlert
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SystemAlertNotifierTest {

    private val context = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val notifier = SystemAlertNotifier(context, NotificationManagerCompat.from(context))

    @Before
    fun setUp() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        notifier.createChannels()
    }

    @Test
    fun `favorites have a channel of their own that is more important than sales`() {
        assertEquals(
            NotificationManager.IMPORTANCE_HIGH,
            manager.getNotificationChannel("favorites").importance,
        )
        assertEquals(
            NotificationManager.IMPORTANCE_DEFAULT,
            manager.getNotificationChannel("sales").importance,
        )
    }

    @Test
    fun `every kind of favorite event says what happened and when`() = runTest {
        val listed = testEvent("e1", ActivityType.FavoriteListed)
        notifier.notify(listed)
        notifier.notify(testEvent("e2", ActivityType.FavoriteSold))
        notifier.notify(testEvent("e3", ActivityType.FavoriteUnlisted))
        notifier.notify(
            testEvent("e4", ActivityType.FavoriteRepriced).copy(previousAmount = 1_450_000),
        )

        assertEquals("Jonas Vermeulen is on the market", posted("e1").title)
        assertTrue(posted("e1").text.startsWith("Listed by Lagos Sound · Asking "))
        assertEquals("Lagos Sound bought Jonas Vermeulen", posted("e2").title)
        assertEquals("Your favorite has a new label", posted("e2").text)
        assertEquals("Jonas Vermeulen is off the market", posted("e3").title)
        assertEquals("Withdrawn by Lagos Sound", posted("e3").text)
        assertEquals("New price for Jonas Vermeulen", posted("e4").title)
        assertEquals("Lagos Sound: was $1,450,000 → now $1,600,000", posted("e4").text)
        assertEquals(listed.occurredAt.toEpochMilliseconds(), posted("e1").`when`)
        assertEquals(
            setOf("favorites"),
            manager.activeNotifications.map { it.notification.channelId }.toSet(),
        )
    }

    @Test
    fun `artists listed at the same moment get a notification each, and each opens its own`() = runTest {
        notifier.notify(testEvent("e1", ActivityType.FavoriteListed))
        notifier.notify(testEvent("e2", ActivityType.FavoriteListed))

        assertEquals(2, manager.activeNotifications.size)
        assertEquals(OpenedAlert("e1", "artist-e1"), posted("e1").tapIntent.toOpenedAlert())
        assertEquals(OpenedAlert("e2", "artist-e2"), posted("e2").tapIntent.toOpenedAlert())
    }

    @Test
    fun `a sale goes to its own channel and opens the app`() = runTest {
        notifier.notify(testEvent("f1", ActivityType.FavoriteListed))
        notifier.notify(testEvent("e1", ActivityType.ArtistSold))

        assertEquals("sales", posted("e1").channelId)
        assertEquals("Lagos Sound bought Jonas Vermeulen", posted("e1").title)
        assertNull(posted("e1").tapIntent.toOpenedAlert())
    }

    @Test
    fun `deals and listings of the user are not announced`() = runTest {
        notifier.notify(testEvent("e1", ActivityType.ArtistBought))
        notifier.notify(testEvent("e2", ActivityType.ArtistListed))
        notifier.notify(testEvent("e3", ActivityType.ArtistUnlisted))
        notifier.notify(testEvent("e4", ActivityType.ArtistRepriced))

        assertEquals(0, manager.activeNotifications.size)
    }

    @Test
    fun `a dismissed event loses its notification and the others stay`() = runTest {
        notifier.notify(testEvent("e1", ActivityType.FavoriteListed))
        notifier.notify(testEvent("e2", ActivityType.FavoriteListed))
        notifier.notify(testEvent("e3", ActivityType.ArtistSold))

        notifier.dismiss("e1")
        assertEquals(setOf("e2", "e3"), manager.activeNotifications.map { it.tag }.toSet())

        notifier.dismissAll()
        assertEquals(0, manager.activeNotifications.size)
    }

    @Test
    fun `nothing is posted without the permission`() = runTest {
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        notifier.notify(testEvent("e1", ActivityType.FavoriteListed))

        assertEquals(0, manager.activeNotifications.size)
    }

    @Test
    fun `reopening from the recent apps is not a new tap`() {
        val intent = OpenedAlert("e1", "artist-1").toIntent(context)
        assertEquals(OpenedAlert("e1", "artist-1"), intent.toOpenedAlert())

        intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        assertNull(intent.toOpenedAlert())
    }

    private fun posted(eventId: String): Notification =
        manager.activeNotifications.single { it.tag == eventId }.notification

    private val Notification.title: String
        get() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    private val Notification.text: String
        get() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    private val Notification.tapIntent: Intent
        get() = shadowOf(contentIntent).savedIntent
}
