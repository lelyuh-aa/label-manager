package com.leliukh.labelmanager

import android.app.Application
import com.leliukh.labelmanager.core.coroutines.di.coroutinesModule
import com.leliukh.labelmanager.core.network.di.apiLoggingModule
import com.leliukh.labelmanager.core.network.di.engineModule
import com.leliukh.labelmanager.core.network.di.networkDataModule
import com.leliukh.labelmanager.core.session.di.sessionDataModule
import com.leliukh.labelmanager.core.session.di.sessionStorageModule
import com.leliukh.labelmanager.core.settings.di.settingsStorageModule
import com.leliukh.labelmanager.features.activity.di.activityDataModule
import com.leliukh.labelmanager.features.activity.di.activityDomainModule
import com.leliukh.labelmanager.features.activity.di.activityModule
import com.leliukh.labelmanager.features.activity.di.activitySignalsModule
import com.leliukh.labelmanager.features.activity.di.activityStorageModule
import com.leliukh.labelmanager.features.artist.di.artistDataModule
import com.leliukh.labelmanager.features.artist.di.artistDomainModule
import com.leliukh.labelmanager.features.artist.di.artistModule
import com.leliukh.labelmanager.features.auth.di.authDataModule
import com.leliukh.labelmanager.features.auth.di.authDomainModule
import com.leliukh.labelmanager.features.auth.di.authModule
import com.leliukh.labelmanager.features.deal.di.dealDataModule
import com.leliukh.labelmanager.features.deal.di.dealDomainModule
import com.leliukh.labelmanager.features.deal.di.dealModule
import com.leliukh.labelmanager.features.entry.di.entryModule
import com.leliukh.labelmanager.features.favorites.di.favoritesDataModule
import com.leliukh.labelmanager.features.favorites.di.favoritesDomainModule
import com.leliukh.labelmanager.features.favorites.di.favoritesModule
import com.leliukh.labelmanager.features.favorites.di.favoritesStorageModule
import com.leliukh.labelmanager.features.home.di.homeModule
import com.leliukh.labelmanager.features.label.di.labelDataModule
import com.leliukh.labelmanager.features.label.di.labelDomainModule
import com.leliukh.labelmanager.features.label.di.labelModule
import com.leliukh.labelmanager.features.label.di.labelStorageModule
import com.leliukh.labelmanager.features.market.di.marketDataModule
import com.leliukh.labelmanager.features.market.di.marketDomainModule
import com.leliukh.labelmanager.features.market.di.marketModule
import com.leliukh.labelmanager.features.profile.di.profileModule
import com.leliukh.labelmanager.features.rating.di.ratingDataModule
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
            sessionDataModule,
            sessionStorageModule,
            settingsStorageModule,
            engineModule,
            apiLoggingModule,
            networkDataModule,
            activityDomainModule,
            activityDataModule,
            activityStorageModule,
            activityModule,
            activitySignalsModule,
            artistDomainModule,
            artistDataModule,
            artistModule,
            authDomainModule,
            authDataModule,
            authModule,
            dealDomainModule,
            dealDataModule,
            dealModule,
            entryModule,
            favoritesDomainModule,
            favoritesDataModule,
            favoritesStorageModule,
            favoritesModule,
            homeModule,
            labelDomainModule,
            labelDataModule,
            labelStorageModule,
            labelModule,
            marketDomainModule,
            marketDataModule,
            marketModule,
            profileModule,
            ratingDataModule,
            ratingModule,
        )
    }
}
