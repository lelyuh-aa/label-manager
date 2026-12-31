package com.leliukh.labelmanager.features.activity.presentation.notification

import com.leliukh.labelmanager.features.activity.presentation.models.OpenedAlert
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class OpenedAlertsTest {

    private val openedAlerts = OpenedAlerts()

    @Test
    fun `a tap waits for the UI and is delivered once`() = runTest {
        openedAlerts.onOpened(alert("e1"))

        assertEquals(alert("e1"), openedAlerts.alerts.first())
        assertNull(withTimeoutOrNull(1.seconds) { openedAlerts.alerts.first() })
    }

    @Test
    fun `only the latest of several waiting taps is delivered`() = runTest {
        openedAlerts.onOpened(alert("e1"))
        openedAlerts.onOpened(alert("e2"))

        assertEquals(alert("e2"), openedAlerts.alerts.first())
        assertNull(withTimeoutOrNull(1.seconds) { openedAlerts.alerts.first() })
    }

    private fun alert(eventId: String) = OpenedAlert(eventId = eventId, artistId = "artist-$eventId")
}
