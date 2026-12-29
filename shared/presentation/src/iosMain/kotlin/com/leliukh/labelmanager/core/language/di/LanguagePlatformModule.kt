package com.leliukh.labelmanager.core.language.di

import com.leliukh.labelmanager.core.language.presentation.AppLanguageSettings
import com.leliukh.labelmanager.core.language.presentation.IosAppLanguageSettings
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * The iOS Settings app behind [AppLanguageSettings].
 */
public val languagePlatformModule: Module = module {
    single<IosAppLanguageSettings>() bind AppLanguageSettings::class
}
