package com.leliukh.labelmanager

import android.app.Application
import com.leliukh.labelmanager.core.app.di.androidPlatformModule
import com.leliukh.labelmanager.core.app.di.appInfoModule
import com.leliukh.labelmanager.core.app.di.sharedAppModule
import com.leliukh.labelmanager.core.network.di.apiLoggingModule
import com.leliukh.labelmanager.core.network.di.backendModule
import com.leliukh.labelmanager.features.activity.di.activityModule
import com.leliukh.labelmanager.features.favorites.di.favoritesModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.annotation.KoinApplication
import org.koin.plugin.module.dsl.startKoin

/**
 * The root of the Koin dependency graph.
 *
 * Koin is started through [startLabelManagerGraph] with this type, which is what lets the Koin
 * compiler plugin check the whole graph at build time, the modules included from `:shared:app`
 * too: a missing dependency or view model fails the build, and so does a `parametersOf` call with
 * a wrong type. A `parametersOf` left out entirely is not caught: the build passes and the screen
 * crashes when it opens.
 */
@KoinApplication
object LabelManagerGraph

/**
 * Starts Koin for [application]: the shared modules of every platform, their Android
 * implementations, and what only this app has. `backendModule` comes from the flavor's own source
 * set.
 *
 * @param application the application, the context every definition gets
 */
fun startLabelManagerGraph(application: Application) {
    startKoin<LabelManagerGraph> {
        androidContext(application)
        modules(
            sharedAppModule,
            androidPlatformModule,
            appInfoModule,
            apiLoggingModule,
            activityModule,
            favoritesModule,
            backendModule,
        )
    }
}
