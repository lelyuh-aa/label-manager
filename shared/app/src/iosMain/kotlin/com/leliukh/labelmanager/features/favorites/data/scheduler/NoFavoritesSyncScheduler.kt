package com.leliukh.labelmanager.features.favorites.data.scheduler

import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesSyncScheduler

/**
 * Schedules nothing: iOS gets its background work in phase 4b. Until then a favorite change that
 * could not be sent waits for the next sync the app makes itself: with the next change of a
 * favorite, a refresh of the favorites, a new session or signing out. In `mock` mode the backend
 * runs in the app, so a change can be refused but never fails on the way.
 */
internal class NoFavoritesSyncScheduler : FavoritesSyncScheduler {

    override fun schedule() = Unit

    override fun cancel() = Unit
}
