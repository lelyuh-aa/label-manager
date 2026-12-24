package com.leliukh.labelmanager.features.activity.di

import android.content.Context
import com.leliukh.labelmanager.core.preferences.data.buildPreferencesDataStore
import com.leliukh.labelmanager.features.activity.data.storage.AlertRepositoryImpl
import com.leliukh.labelmanager.features.activity.domain.repository.AlertRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

private const val PREFERENCES_NAME = "sale-alerts"

/**
 * Where Android keeps the alert checkpoint.
 */
public val activityStorageModule: Module = module {
    single { create(::buildAlertRepository) }
}

private fun buildAlertRepository(context: Context): AlertRepository =
    AlertRepositoryImpl(buildPreferencesDataStore(context, PREFERENCES_NAME))
