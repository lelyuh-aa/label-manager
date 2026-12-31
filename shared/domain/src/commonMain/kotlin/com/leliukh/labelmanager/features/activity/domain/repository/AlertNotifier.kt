package com.leliukh.labelmanager.features.activity.domain.repository

import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent

/**
 * Shows events to the user outside the app, and takes them back once they were read in it.
 */
public interface AlertNotifier {

    /**
     * Announcing the same event again replaces the first announcement.
     *
     * @param event the event to announce
     */
    public suspend fun notify(event: ActivityEvent)

    /**
     * Removes the announcement of an event; nothing happens when it is not shown.
     *
     * @param eventId the event
     */
    public fun dismiss(eventId: String)

    /** Removes every announcement. */
    public fun dismissAll()

    /**
     * Shows how many events are unread on the app's icon, where the platform lets the app decide that.
     *
     * @param count unread events; 0 removes the number
     */
    public suspend fun showUnreadCount(count: Int)
}
