package com.leliukh.labelmanager.features.activity.presentation.notification

import com.leliukh.labelmanager.features.activity.presentation.models.OpenedAlert
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Tapped notifications on their way to the UI.
 *
 * A tap can start the app, and iOS reports it before there is a UI. So the tap waits here until
 * the UI collects [alerts], which gets each tap once. Only the latest one waits.
 */
internal class OpenedAlerts {

    private val channel = Channel<OpenedAlert>(Channel.CONFLATED)

    /** The taps, each delivered once; for one collector. */
    val alerts: Flow<OpenedAlert> = channel.receiveAsFlow()

    /** @param alert the tapped notification */
    fun onOpened(alert: OpenedAlert) {
        channel.trySend(alert)
    }
}
