package com.leliukh.labelmanager.core.app

import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.core.settings.domain.repository.FakeSettingsRepository
import com.leliukh.labelmanager.features.activity.domain.interactor.ActivityInteractor
import com.leliukh.labelmanager.features.activity.domain.interactor.AlertsInteractor
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.repository.AlertNotifier
import com.leliukh.labelmanager.features.activity.domain.repository.FakeActivityRepository
import com.leliukh.labelmanager.features.activity.domain.repository.FakeAlertRepository
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.FakeFavoritesSyncScheduler
import com.leliukh.labelmanager.features.label.domain.repository.FakeLabelRepository
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow

/**
 * The interactors [AppSubscriptions] starts, on fakes, signed out.
 */
class InteractorsFixture {

    val sessions = FakeSessionRepository(initial = null)
    val favorites = FakeFavoritesRepository()
    val alerts = FakeAlertRepository()

    /** How many times the activity signals have been listened to. */
    var signalListeners = 0
        private set

    val favoritesInteractor = FavoritesInteractor(sessions, favorites, FakeFavoritesSyncScheduler())

    val alertsInteractor = AlertsInteractor(
        sessionRepository = sessions,
        settingsRepository = FakeSettingsRepository(),
        activityInteractor = ActivityInteractor(FakeActivityRepository(), FakeLabelRepository()),
        favoritesInteractor = favoritesInteractor,
        alertRepository = alerts,
        signals = {
            flow {
                signalListeners++
                awaitCancellation()
            }
        },
        notifier = object : AlertNotifier {
            override suspend fun notify(event: ActivityEvent) = Unit
        },
    )
}
