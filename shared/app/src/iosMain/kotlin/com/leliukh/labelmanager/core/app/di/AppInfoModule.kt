package com.leliukh.labelmanager.core.app.di

import com.leliukh.labelmanager.core.app.BundleAppInfo
import com.leliukh.labelmanager.shared.core.AppInfo
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

/**
 * Bindings of what the app knows about itself.
 */
internal val appInfoModule: Module = module {
    single<AppInfo> { create(::buildAppInfo) }
}

private fun buildAppInfo(): AppInfo = BundleAppInfo()
