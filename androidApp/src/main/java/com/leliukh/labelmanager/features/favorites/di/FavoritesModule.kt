package com.leliukh.labelmanager.features.favorites.di

import com.leliukh.labelmanager.features.favorites.data.worker.FavoritesSyncWorker
import com.leliukh.labelmanager.features.favorites.data.worker.WorkManagerFavoritesSyncScheduler
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesSyncScheduler
import com.leliukh.labelmanager.features.favorites.presentation.viewmodel.FavoritesViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.viewModel
import org.koin.plugin.module.dsl.worker

/**
 * Bindings of the favorites feature in the app: its screens and its background sync.
 */
val favoritesModule = module {
    single<FavoritesSyncScheduler> { create(::WorkManagerFavoritesSyncScheduler) }
    viewModel<FavoritesViewModel>()
    worker<FavoritesSyncWorker>()
}
