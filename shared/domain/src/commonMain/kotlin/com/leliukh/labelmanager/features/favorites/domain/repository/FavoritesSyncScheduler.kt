package com.leliukh.labelmanager.features.favorites.domain.repository

/**
 * Sends waiting favorite changes in the background once a network is available, retrying with
 * backoff, even when the app is closed.
 */
public interface FavoritesSyncScheduler {

    /** Makes sure a background sync will run; safe to call again while one is waiting. */
    public fun schedule()

    /** Drops a waiting background sync, e.g. after signing out. */
    public fun cancel()
}
