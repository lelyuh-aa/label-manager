package com.leliukh.labelmanager.features.activity.domain.repository

import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent

/** [AlertNotifier] that remembers what it was told. */
public class FakeAlertNotifier : AlertNotifier {

    /** Ids of the announced events, also of those taken back later. */
    public val announced: MutableList<String> = mutableListOf()

    /** Ids of the events whose announcement is shown now. */
    public val shown: MutableSet<String> = mutableSetOf()

    /** The number on the app's icon; null before it was set. */
    public var unreadCount: Int? = null

    /** Runs before an event is announced. */
    public var onNotify: suspend () -> Unit = {}

    override suspend fun notify(event: ActivityEvent) {
        onNotify()
        announced += event.id
        shown += event.id
    }

    override fun dismiss(eventId: String) {
        shown -= eventId
    }

    override fun dismissAll() {
        shown.clear()
    }

    override suspend fun showUnreadCount(count: Int) {
        unreadCount = count
    }
}
