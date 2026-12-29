package com.leliukh.labelmanager

import android.app.Application
import com.leliukh.labelmanager.core.app.di.appInfoModule
import com.leliukh.labelmanager.core.coroutines.di.coroutinesModule
import com.leliukh.labelmanager.core.network.di.apiLoggingModule
import com.leliukh.labelmanager.core.network.di.engineModule
import com.leliukh.labelmanager.core.network.di.networkDataModule
import com.leliukh.labelmanager.core.session.di.sessionDataModule
import com.leliukh.labelmanager.core.session.di.sessionStorageModule
import com.leliukh.labelmanager.core.settings.di.settingsStorageModule
import com.leliukh.labelmanager.core.text.di.textPlatformModule
import com.leliukh.labelmanager.core.language.di.languagePlatformModule
import com.leliukh.labelmanager.features.activity.di.activityDataModule
import com.leliukh.labelmanager.features.activity.di.activityDomainModule
import com.leliukh.labelmanager.features.activity.di.activityModule
import com.leliukh.labelmanager.features.activity.di.activityPresentationModule
import com.leliukh.labelmanager.features.activity.di.activitySignalsModule
import com.leliukh.labelmanager.features.activity.di.activityStorageModule
import com.leliukh.labelmanager.features.artist.di.artistDataModule
import com.leliukh.labelmanager.features.artist.di.artistDomainModule
import com.leliukh.labelmanager.features.artist.di.artistPresentationModule
import com.leliukh.labelmanager.features.auth.di.authDataModule
import com.leliukh.labelmanager.features.auth.di.authDomainModule
import com.leliukh.labelmanager.features.auth.di.authPresentationModule
import com.leliukh.labelmanager.features.deal.di.dealDataModule
import com.leliukh.labelmanager.features.deal.di.dealDomainModule
import com.leliukh.labelmanager.features.deal.di.dealPresentationModule
import com.leliukh.labelmanager.features.entry.di.entryPresentationModule
import com.leliukh.labelmanager.features.favorites.di.favoritesDataModule
import com.leliukh.labelmanager.features.favorites.di.favoritesDomainModule
import com.leliukh.labelmanager.features.favorites.di.favoritesModule
import com.leliukh.labelmanager.features.favorites.di.favoritesPresentationModule
import com.leliukh.labelmanager.features.favorites.di.favoritesStorageModule
import com.leliukh.labelmanager.features.home.di.homePresentationModule
import com.leliukh.labelmanager.features.label.di.labelDataModule
import com.leliukh.labelmanager.features.label.di.labelDomainModule
import com.leliukh.labelmanager.features.label.di.labelPresentationModule
import com.leliukh.labelmanager.features.label.di.labelStorageModule
import com.leliukh.labelmanager.features.market.di.marketDataModule
import com.leliukh.labelmanager.features.market.di.marketDomainModule
import com.leliukh.labelmanager.features.market.di.marketPresentationModule
import com.leliukh.labelmanager.features.profile.di.profilePresentationModule
import com.leliukh.labelmanager.features.rating.di.ratingDataModule
import com.leliukh.labelmanager.features.rating.di.ratingPresentationModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.annotation.KoinApplication
import org.koin.plugin.module.dsl.startKoin

/**
 * The root of the Koin dependency graph.
 *
 * Koin is started through [startLabelManagerGraph] with this type, which is what lets the Koin
 * compiler plugin check the whole graph at build time: a missing dependency or view model fails the
 * build, and so does a `parametersOf` call with a wrong type. A `parametersOf` left out entirely is
 * not caught: the build passes and the screen crashes when it opens.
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
            appInfoModule,
            coroutinesModule,
            sessionDataModule,
            sessionStorageModule,
            settingsStorageModule,
            textPlatformModule,
            languagePlatformModule,
            engineModule,
            apiLoggingModule,
            networkDataModule,
            activityDomainModule,
            activityDataModule,
            activityStorageModule,
            activityPresentationModule,
            activityModule,
            activitySignalsModule,
            artistDomainModule,
            artistDataModule,
            artistPresentationModule,
            authDomainModule,
            authDataModule,
            authPresentationModule,
            dealDomainModule,
            dealDataModule,
            dealPresentationModule,
            entryPresentationModule,
            favoritesDomainModule,
            favoritesDataModule,
            favoritesStorageModule,
            favoritesPresentationModule,
            favoritesModule,
            homePresentationModule,
            labelDomainModule,
            labelDataModule,
            labelStorageModule,
            labelPresentationModule,
            marketDomainModule,
            marketDataModule,
            marketPresentationModule,
            profilePresentationModule,
            ratingDataModule,
            ratingPresentationModule,
        )
    }
}
