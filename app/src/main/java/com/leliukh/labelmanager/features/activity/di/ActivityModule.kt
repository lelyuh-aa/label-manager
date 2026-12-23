package com.leliukh.labelmanager.features.activity.di

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.leliukh.labelmanager.features.activity.data.api.ActivityApi
import com.leliukh.labelmanager.features.activity.data.api.LiveActivityApi
import com.leliukh.labelmanager.features.activity.data.repository.ActivityRepositoryImpl
import com.leliukh.labelmanager.features.activity.data.storage.AlertRepositoryImpl
import com.leliukh.labelmanager.features.activity.data.worker.AlertsCheckWorker
import com.leliukh.labelmanager.features.activity.domain.interactor.ActivityInteractor
import com.leliukh.labelmanager.features.activity.domain.interactor.AlertsInteractor
import com.leliukh.labelmanager.features.activity.domain.repository.ActivityRepository
import com.leliukh.labelmanager.features.activity.domain.repository.AlertNotifier
import com.leliukh.labelmanager.features.activity.domain.repository.AlertRepository
import com.leliukh.labelmanager.features.activity.presentation.notification.SystemAlertNotifier
import com.leliukh.labelmanager.features.activity.presentation.viewmodel.ActivityViewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single
import org.koin.plugin.module.dsl.viewModel
import org.koin.plugin.module.dsl.worker

private const val PREFERENCES_NAME = "sale-alerts"

/**
 * Bindings of the activity feature. The flavor's own `activitySignalsModule` adds how new events
 * are signalled.
 */
val activityModule = module {
    single<ActivityApi>()
    single<LiveActivityApi>()
    single<ActivityRepository> { create(::ActivityRepositoryImpl) }
    single { create(::buildAlertRepository) }
    single { create(NotificationManagerCompat::from) }
    single<SystemAlertNotifier>() bind AlertNotifier::class
    single<ActivityInteractor>()
    single<AlertsInteractor>()
    viewModel<ActivityViewModel>()
    worker<AlertsCheckWorker>()
}

private fun buildAlertRepository(context: Context): AlertRepository =
    AlertRepositoryImpl(context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE))
