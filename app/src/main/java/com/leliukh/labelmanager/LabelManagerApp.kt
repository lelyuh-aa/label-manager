package com.leliukh.labelmanager

import com.leliukh.labelmanager.core.coroutines.di.ApplicationScope
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.leliukh.labelmanager.features.activity.data.worker.SalesCheckWorker
import com.leliukh.labelmanager.features.activity.presentation.notification.SaleNotifier
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point and the root of the Hilt dependency graph.
 *
 * WorkManager is initialised on demand with Hilt's worker factory, so workers get their
 * dependencies injected; the background sale check is scheduled on every start, and favorites
 * follow the session for the life of the app.
 */
@HiltAndroidApp
class LabelManagerApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var saleNotifier: SaleNotifier

    @Inject
    lateinit var favoritesInteractor: FavoritesInteractor

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        saleNotifier.createChannel()
        SalesCheckWorker.schedule(this)
        applicationScope.launch { favoritesInteractor.followSession() }
    }
}
