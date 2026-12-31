package com.leliukh.labelmanager.features.favorites.data.scheduler

import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesSyncScheduler

/**
 * [FavoritesSyncScheduler] on iOS, where nothing has to be scheduled for favorites alone.
 *
 * The app's one background task is requested whenever the app leaves the screen, and it always sends
 * waiting changes. After signing out it finds no session and does nothing, so there is nothing to cancel
 * either. While the app is open, a change that could not be sent waits for the next sync the app makes
 * itself; trying again by itself comes with `remote` mode in phase 4c.
 */
internal class IosFavoritesSyncScheduler : FavoritesSyncScheduler {

    override fun schedule() = Unit

    override fun cancel() = Unit
}
