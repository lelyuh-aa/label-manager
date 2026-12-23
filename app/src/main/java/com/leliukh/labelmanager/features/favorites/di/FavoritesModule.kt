package com.leliukh.labelmanager.features.favorites.di

import android.content.Context
import androidx.room.Room
import com.leliukh.labelmanager.features.favorites.data.api.FavoritesApi
import com.leliukh.labelmanager.features.favorites.data.db.FavoritesDatabase
import com.leliukh.labelmanager.features.favorites.data.repository.FavoritesRepositoryImpl
import com.leliukh.labelmanager.features.favorites.data.worker.FavoritesSyncWorker
import com.leliukh.labelmanager.features.favorites.data.worker.WorkManagerFavoritesSyncScheduler
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesSyncScheduler
import com.leliukh.labelmanager.features.favorites.presentation.viewmodel.FavoritesViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single
import org.koin.plugin.module.dsl.viewModel
import org.koin.plugin.module.dsl.worker

private const val DATABASE_NAME = "favorites.db"

/**
 * Bindings of the favorites feature.
 *
 * The database holds changes the server has not seen yet, so it has no destructive fallback: a
 * schema change without a migration fails loudly instead of losing them.
 */
val favoritesModule = module {
    single<FavoritesApi>()
    single { create(::buildFavoritesDatabase) }
    single { create(::buildFavoritesRepository) }
    single<FavoritesSyncScheduler> { create(::WorkManagerFavoritesSyncScheduler) }
    single<FavoritesInteractor>()
    viewModel<FavoritesViewModel>()
    worker<FavoritesSyncWorker>()
}

private fun buildFavoritesDatabase(context: Context): FavoritesDatabase =
    Room.databaseBuilder(context, FavoritesDatabase::class.java, DATABASE_NAME).build()

private fun buildFavoritesRepository(
    api: FavoritesApi,
    database: FavoritesDatabase,
): FavoritesRepository = FavoritesRepositoryImpl(api, database.favoritesDao())
