package com.leliukh.labelmanager.core.language.di

import com.leliukh.labelmanager.core.language.presentation.AndroidAppLanguageSettings
import com.leliukh.labelmanager.core.language.presentation.AppLanguageSettings
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * The Android system settings behind [AppLanguageSettings].
 */
public val languagePlatformModule: Module = module {
    single<AndroidAppLanguageSettings>() bind AppLanguageSettings::class
}
