package com.leliukh.labelmanager.features.favorites.di

import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * Business rules of the favorites feature.
 */
public val favoritesDomainModule: Module = module {
    single<FavoritesInteractor>()
}
