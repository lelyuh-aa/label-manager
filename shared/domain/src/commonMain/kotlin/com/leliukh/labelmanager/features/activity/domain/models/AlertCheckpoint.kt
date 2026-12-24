package com.leliukh.labelmanager.features.activity.domain.models

import kotlin.time.Instant

/**
 * How far the events of an account were announced.
 *
 * @property reachedAt moment of the newest event seen; [NOTHING_SEEN] for a feed that was empty
 * @property recentIds ids of the events seen shortly before [reachedAt], to tell them from an
 *   event that happened in the same moment but reached the feed later
 */
public data class AlertCheckpoint(
    val reachedAt: Instant,
    val recentIds: Set<String>,
) {

    public companion object {
        public val NOTHING_SEEN: Instant = Instant.fromEpochMilliseconds(0)
    }
}
