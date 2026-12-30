package com.leliukh.labelmanager

import android.app.Application
import androidx.work.Configuration
import com.leliukh.labelmanager.core.app.AppSubscriptions
import com.leliukh.labelmanager.features.activity.data.worker.AlertsCheckWorker
import com.leliukh.labelmanager.features.activity.presentation.notification.SystemAlertNotifier
import org.koin.android.ext.android.inject
import org.koin.androidx.workmanager.factory.KoinWorkerFactory

/**
 * Application entry point. It starts the Koin dependency graph, [LabelManagerGraph], before
 * anything else.
 *
 * WorkManager is initialised on demand with Koin's worker factory, so workers get their
 * dependencies injected; the background check for alerts is scheduled on every start, and the
 * shared [AppSubscriptions] run for the life of the app.
 */
class LabelManagerApp : Application(), Configuration.Provider {

    private val alertNotifier: SystemAlertNotifier by inject()

    private val appSubscriptions: AppSubscriptions by inject()

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(KoinWorkerFactory()).build()

    override fun onCreate() {
        super.onCreate()
        startLabelManagerGraph(this)
        alertNotifier.createChannels()
        AlertsCheckWorker.schedule(this)
        appSubscriptions.start()
    }
}
