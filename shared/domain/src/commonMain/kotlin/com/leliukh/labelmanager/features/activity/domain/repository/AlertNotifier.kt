package com.leliukh.labelmanager.features.activity.domain.repository

import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent

/**
 * Shows an event to the user outside the app.
 */
public interface AlertNotifier {

    /**
     * Announcing the same event again replaces the first announcement.
     *
     * @param event the event to announce
     */
    public suspend fun notify(event: ActivityEvent)
}
