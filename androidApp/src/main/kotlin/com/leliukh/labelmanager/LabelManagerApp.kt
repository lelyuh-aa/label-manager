package com.leliukh.labelmanager

import android.app.Application
import androidx.work.Configuration
import com.leliukh.labelmanager.core.coroutines.di.ApplicationScope
import com.leliukh.labelmanager.features.activity.data.worker.AlertsCheckWorker
import com.leliukh.labelmanager.features.activity.domain.interactor.AlertsInteractor
import com.leliukh.labelmanager.features.activity.presentation.notification.SystemAlertNotifier
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.workmanager.factory.KoinWorkerFactory
import org.koin.core.qualifier.named

/**
 * Application entry point. It starts the Koin dependency graph, [LabelManagerGraph], before
 * anything else.
 *
 * WorkManager is initialised on demand with Koin's worker factory, so workers get their
 * dependencies injected; the background check for alerts is scheduled on every start, and alerts
 * and favorites follow the session for the life of the app.
 */
class LabelManagerApp : Application(), Configuration.Provider {

    private val alertNotifier: SystemAlertNotifier by inject()

    private val favoritesInteractor: FavoritesInteractor by inject()

    private val alertsInteractor: AlertsInteractor by inject()

    private val applicationScope: CoroutineScope by inject(named<ApplicationScope>())

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(KoinWorkerFactory()).build()

    override fun onCreate() {
        super.onCreate()
        startLabelManagerGraph(this)
        alertNotifier.createChannels()
        AlertsCheckWorker.schedule(this)
        applicationScope.launch { favoritesInteractor.followSession() }
        applicationScope.launch { alertsInteractor.followSession() }
        applicationScope.launch { alertsInteractor.followSignals() }
    }
}
