package com.leliukh.labelmanager.features.activity.di

import androidx.core.app.NotificationManagerCompat
import com.leliukh.labelmanager.features.activity.data.worker.AlertsCheckWorker
import com.leliukh.labelmanager.features.activity.domain.repository.AlertNotifier
import com.leliukh.labelmanager.features.activity.presentation.notification.SystemAlertNotifier
import com.leliukh.labelmanager.features.activity.presentation.viewmodel.ActivityViewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single
import org.koin.plugin.module.dsl.viewModel
import org.koin.plugin.module.dsl.worker

/**
 * Bindings of the activity feature. The flavor's own `activitySignalsModule` adds how new events
 * are signalled.
 */
val activityModule = module {
    single { create(NotificationManagerCompat::from) }
    single<SystemAlertNotifier>() bind AlertNotifier::class
    viewModel<ActivityViewModel>()
    worker<AlertsCheckWorker>()
}
