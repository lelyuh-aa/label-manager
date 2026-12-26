package com.leliukh.labelmanager.core.app.di

import com.leliukh.labelmanager.core.app.BuildConfigAppInfo
import com.leliukh.labelmanager.shared.core.AppInfo
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * Bindings of what the app knows about itself.
 */
val appInfoModule = module {
    single<BuildConfigAppInfo>() bind AppInfo::class
}
