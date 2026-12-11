package com.leliukh.labelmanager

import com.leliukh.labelmanager.core.coroutines.di.ApplicationScope
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.leliukh.labelmanager.features.activity.data.worker.AlertsCheckWorker
import com.leliukh.labelmanager.features.activity.domain.interactor.AlertsInteractor
import com.leliukh.labelmanager.features.activity.presentation.notification.SystemAlertNotifier
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point and the root of the Hilt dependency graph.
 *
 * WorkManager is initialised on demand with Hilt's worker factory, so workers get their
 * dependencies injected; the background check for alerts is scheduled on every start, and alerts
 * and favorites follow the session for the life of the app.
 */
@HiltAndroidApp
class LabelManagerApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var alertNotifier: SystemAlertNotifier

    @Inject
    lateinit var favoritesInteractor: FavoritesInteractor

    @Inject
    lateinit var alertsInteractor: AlertsInteractor

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        alertNotifier.createChannels()
        AlertsCheckWorker.schedule(this)
        applicationScope.launch { favoritesInteractor.followSession() }
        applicationScope.launch { alertsInteractor.followSession() }
        applicationScope.launch { alertsInteractor.followSignals() }
    }
}
