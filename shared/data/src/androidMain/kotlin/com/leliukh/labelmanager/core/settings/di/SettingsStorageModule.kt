package com.leliukh.labelmanager.core.settings.di

import android.content.Context
import com.leliukh.labelmanager.core.preferences.data.buildPreferencesDataStore
import com.leliukh.labelmanager.core.settings.data.repository.SettingsRepositoryImpl
import com.leliukh.labelmanager.core.settings.domain.repository.SettingsRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

private const val PREFERENCES_NAME = "settings"

/**
 * Where Android keeps the app settings.
 */
public val settingsStorageModule: Module = module {
    single { create(::buildSettingsRepository) }
}

private fun buildSettingsRepository(context: Context): SettingsRepository =
    SettingsRepositoryImpl(buildPreferencesDataStore(context, PREFERENCES_NAME))
