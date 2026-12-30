package com.leliukh.labelmanager.features.activity.di

import com.leliukh.labelmanager.core.preferences.data.buildPreferencesDataStore
import com.leliukh.labelmanager.features.activity.data.storage.AlertRepositoryImpl
import com.leliukh.labelmanager.features.activity.domain.repository.AlertRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

private const val PREFERENCES_NAME = "sale-alerts"

/**
 * Where iOS keeps the alert checkpoint.
 */
public val activityStorageModule: Module = module {
    single { create(::buildAlertRepository) }
}

private fun buildAlertRepository(): AlertRepository =
    AlertRepositoryImpl(buildPreferencesDataStore(PREFERENCES_NAME))
