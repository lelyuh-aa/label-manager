package com.leliukh.labelmanager.features.favorites.di

import com.leliukh.labelmanager.features.favorites.data.scheduler.IosFavoritesSyncScheduler
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesSyncScheduler
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * Bindings of the favorites feature on iOS.
 */
internal val favoritesModule: Module = module {
    single<IosFavoritesSyncScheduler>() bind FavoritesSyncScheduler::class
}
