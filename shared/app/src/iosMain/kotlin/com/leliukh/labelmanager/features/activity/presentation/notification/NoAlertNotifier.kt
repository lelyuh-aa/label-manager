package com.leliukh.labelmanager.features.activity.presentation.notification

import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.repository.AlertNotifier

/**
 * Announces nothing outside the app: iOS gets its notifications, with the permission they need, in
 * phase 4b. Every event is still in the Activity feed and its badge.
 */
internal class NoAlertNotifier : AlertNotifier {

    override suspend fun notify(event: ActivityEvent) = Unit
}
