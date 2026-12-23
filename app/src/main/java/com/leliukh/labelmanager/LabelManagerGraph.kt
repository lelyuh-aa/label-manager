package com.leliukh.labelmanager

import android.app.Application
import com.leliukh.labelmanager.core.coroutines.di.coroutinesModule
import com.leliukh.labelmanager.core.network.di.engineModule
import com.leliukh.labelmanager.core.network.di.networkModule
import com.leliukh.labelmanager.core.session.di.sessionModule
import com.leliukh.labelmanager.core.settings.di.settingsModule
import com.leliukh.labelmanager.features.activity.di.activityModule
import com.leliukh.labelmanager.features.activity.di.activitySignalsModule
import com.leliukh.labelmanager.features.artist.di.artistModule
import com.leliukh.labelmanager.features.auth.di.authModule
import com.leliukh.labelmanager.features.deal.di.dealModule
import com.leliukh.labelmanager.features.entry.di.entryModule
import com.leliukh.labelmanager.features.favorites.di.favoritesModule
import com.leliukh.labelmanager.features.home.di.homeModule
import com.leliukh.labelmanager.features.label.di.labelModule
import com.leliukh.labelmanager.features.market.di.marketModule
import com.leliukh.labelmanager.features.profile.di.profileModule
import com.leliukh.labelmanager.features.rating.di.ratingModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.annotation.KoinApplication
import org.koin.plugin.module.dsl.startKoin

/**
 * The root of the Koin dependency graph.
 *
 * Koin is started through [startLabelManagerGraph] with this type, which is what lets the Koin
 * compiler plugin check the whole graph at build time: every dependency, view model and
 * `parametersOf` call has to match a definition, or the build fails.
 */
@KoinApplication
object LabelManagerGraph

/**
 * Starts Koin for [application] with every module of the app. `engineModule` and
 * `activitySignalsModule` come from the flavor's own source set.
 *
 * @param application the application, the context every definition gets
 */
fun startLabelManagerGraph(application: Application) {
    startKoin<LabelManagerGraph> {
        androidContext(application)
        modules(
            coroutinesModule,
            sessionModule,
            settingsModule,
            engineModule,
            networkModule,
            activityModule,
            activitySignalsModule,
            artistModule,
            authModule,
            dealModule,
            entryModule,
            favoritesModule,
            homeModule,
            labelModule,
            marketModule,
            profileModule,
            ratingModule,
        )
    }
}
