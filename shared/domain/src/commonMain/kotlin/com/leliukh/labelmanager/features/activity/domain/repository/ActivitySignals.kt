package com.leliukh.labelmanager.features.activity.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Tells at once when something happened that the activity feed has not shown yet.
 *
 * A signal carries no event: the feed stays the only source, so a repeated or missed signal does no
 * harm, and another way to deliver it can be added without touching the alerts.
 */
public fun interface ActivitySignals {

    /**
     * @return a signal for every change of the signed-in label's feed, and one whenever
     *   listening starts, as something may have happened before
     */
    public fun newEvents(): Flow<Unit>
}
