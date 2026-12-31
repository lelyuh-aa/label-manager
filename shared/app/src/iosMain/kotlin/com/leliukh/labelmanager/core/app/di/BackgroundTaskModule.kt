package com.leliukh.labelmanager.core.app.di

import com.leliukh.labelmanager.core.app.BackgroundTask
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * The background task of the iOS app and what it does.
 */
internal val backgroundTaskModule: Module = module {
    includes(backgroundCheckModule)
    single<BackgroundTask>()
}
