package com.leliukh.labelmanager.core.app

import com.leliukh.labelmanager.features.activity.domain.interactor.AlertsInteractor
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * What runs in the background for the life of the app, whatever is on screen: favorites and alerts
 * follow the session, new events are announced as soon as they are signalled, and announcements and the
 * number on the app's icon follow what was read.
 *
 * Each platform calls [start] once, right after the dependency graph has started.
 *
 * @param favoritesInteractor loads the favorites of a new session and forgets them on sign-out
 * @param alertsInteractor sets the alert checkpoint of a new session and announces new events
 * @param applicationScope the scope that lives as long as the app
 */
public class AppSubscriptions(
    private val favoritesInteractor: FavoritesInteractor,
    private val alertsInteractor: AlertsInteractor,
    private val applicationScope: CoroutineScope,
) {

    /** Starts every subscription in the application scope. */
    public fun start() {
        applicationScope.launch { favoritesInteractor.followSession() }
        applicationScope.launch { alertsInteractor.followSession() }
        applicationScope.launch { alertsInteractor.followSignals() }
        applicationScope.launch { alertsInteractor.followReads() }
        applicationScope.launch { alertsInteractor.followUnreadCount() }
    }
}
