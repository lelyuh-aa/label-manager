package com.leliukh.labelmanager.features.activity.domain.models

/** What was just read in the activity feed. */
public sealed interface ActivityRead {

    /** @property eventId the one event that was read */
    public data class One(val eventId: String) : ActivityRead

    /** Nothing unread is left. */
    public data object All : ActivityRead
}
