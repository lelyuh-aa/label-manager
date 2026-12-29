package com.leliukh.labelmanager.core.app.di

import com.leliukh.labelmanager.core.app.AppSubscriptions
import com.leliukh.labelmanager.core.coroutines.di.coroutinesModule
import com.leliukh.labelmanager.core.network.di.networkDataModule
import com.leliukh.labelmanager.core.session.di.sessionDataModule
import com.leliukh.labelmanager.features.activity.di.activityDataModule
import com.leliukh.labelmanager.features.activity.di.activityDomainModule
import com.leliukh.labelmanager.features.activity.di.activityPresentationModule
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
import com.leliukh.labelmanager.features.favorites.di.favoritesPresentationModule
import com.leliukh.labelmanager.features.home.di.homePresentationModule
import com.leliukh.labelmanager.features.label.di.labelDataModule
import com.leliukh.labelmanager.features.label.di.labelDomainModule
import com.leliukh.labelmanager.features.label.di.labelPresentationModule
import com.leliukh.labelmanager.features.market.di.marketDataModule
import com.leliukh.labelmanager.features.market.di.marketDomainModule
import com.leliukh.labelmanager.features.market.di.marketPresentationModule
import com.leliukh.labelmanager.features.profile.di.profilePresentationModule
import com.leliukh.labelmanager.features.rating.di.ratingDataModule
import com.leliukh.labelmanager.features.rating.di.ratingPresentationModule
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Every shared module of the app, the same on every platform: domain, data and presentation of each
 * feature, the application scope and [AppSubscriptions].
 *
 * The platform adds the rest when it starts the graph: its storage and platform modules
 * (`androidPlatformModule` on Android), what only the app knows (`AppInfo`, `ApiLogging`, alerts and
 * background work) and the backend, in-process or remote.
 */
public val sharedAppModule: Module = module {
    includes(
        coroutinesModule,
        appSubscriptionsModule,
        sessionDataModule,
        networkDataModule,
        activityDomainModule,
        activityDataModule,
        activityPresentationModule,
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
        favoritesPresentationModule,
        homePresentationModule,
        labelDomainModule,
        labelDataModule,
        labelPresentationModule,
        marketDomainModule,
        marketDataModule,
        marketPresentationModule,
        profilePresentationModule,
        ratingDataModule,
        ratingPresentationModule,
    )
}
