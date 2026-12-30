package com.leliukh.labelmanager.core.app

import com.leliukh.labelmanager.core.app.di.appInfoModule
import com.leliukh.labelmanager.core.app.di.iosPlatformModule
import com.leliukh.labelmanager.core.app.di.sharedAppModule
import com.leliukh.labelmanager.core.network.di.apiLoggingModule
import com.leliukh.labelmanager.core.network.di.backendModule
import com.leliukh.labelmanager.features.activity.di.activityModule
import com.leliukh.labelmanager.features.favorites.di.favoritesModule
import org.koin.core.annotation.KoinApplication
import org.koin.plugin.module.dsl.startKoin

/**
 * The root of the Koin dependency graph on iOS.
 *
 * Koin is started with this type, so the Koin compiler plugin checks the whole iOS graph when the
 * framework is built, as it does for Android's `LabelManagerGraph`.
 */
@KoinApplication
internal object IosGraph

/**
 * Starts the shared part of the app: the Koin graph with every module the iOS app needs, and the
 * [AppSubscriptions]. Called by the Xcode project once, when the app starts, before any screen.
 * From Swift: `LabelManagerEntryKt.startLabelManager()`.
 *
 * Nothing here is expected to fail, so it throws nothing to Swift: a failure is a bug and ends the
 * app, with the Kotlin stack trace in the system log.
 */
public fun startLabelManager() {
    logUnhandledExceptions()
    val koin = startKoin<IosGraph> {
        modules(
            sharedAppModule,
            iosPlatformModule,
            appInfoModule,
            apiLoggingModule,
            activityModule,
            favoritesModule,
            backendModule,
        )
    }.koin
    koin.get<AppSubscriptions>().start()
}
