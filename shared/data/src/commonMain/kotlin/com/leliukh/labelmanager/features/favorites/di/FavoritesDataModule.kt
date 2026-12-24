package com.leliukh.labelmanager.features.favorites.di

import com.leliukh.labelmanager.features.favorites.data.api.FavoritesApi
import com.leliukh.labelmanager.features.favorites.data.db.FavoritesDatabase
import com.leliukh.labelmanager.features.favorites.data.repository.FavoritesRepositoryImpl
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single

/**
 * The API and the repository of the favorites feature.
 */
public val favoritesDataModule: Module = module {
    single<FavoritesApi>()
    single { create(::buildFavoritesRepository) }
}

private fun buildFavoritesRepository(
    api: FavoritesApi,
    database: FavoritesDatabase,
): FavoritesRepository = FavoritesRepositoryImpl(api, database.favoritesDao())
