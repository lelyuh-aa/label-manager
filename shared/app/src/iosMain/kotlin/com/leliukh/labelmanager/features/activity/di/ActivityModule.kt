package com.leliukh.labelmanager.features.activity.di

import com.leliukh.labelmanager.features.activity.domain.repository.AlertNotifier
import com.leliukh.labelmanager.features.activity.presentation.notification.NoAlertNotifier
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * Bindings of the activity feature on iOS.
 */
internal val activityModule: Module = module {
    single<NoAlertNotifier>() bind AlertNotifier::class
}
