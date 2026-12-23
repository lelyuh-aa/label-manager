package com.leliukh.labelmanager.core.settings.di

import android.content.Context
import com.leliukh.labelmanager.core.settings.data.repository.SettingsRepositoryImpl
import com.leliukh.labelmanager.core.settings.domain.repository.SettingsRepository
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

private const val PREFERENCES_NAME = "settings"

/**
 * Bindings of the app settings.
 */
val settingsModule = module {
    single { create(::buildSettingsRepository) }
}

private fun buildSettingsRepository(context: Context): SettingsRepository =
    SettingsRepositoryImpl(context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE))
