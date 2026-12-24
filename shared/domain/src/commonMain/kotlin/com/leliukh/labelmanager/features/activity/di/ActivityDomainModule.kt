package com.leliukh.labelmanager.features.activity.di

import com.leliukh.labelmanager.features.activity.domain.interactor.ActivityInteractor
import com.leliukh.labelmanager.features.activity.domain.interactor.AlertsInteractor
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * Business rules of the activity feature.
 */
public val activityDomainModule: Module = module {
    single<ActivityInteractor>()
    single<AlertsInteractor>()
}
