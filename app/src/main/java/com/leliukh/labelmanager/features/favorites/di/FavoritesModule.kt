package com.leliukh.labelmanager.features.favorites.di

import android.content.Context
import androidx.room.Room
import com.leliukh.labelmanager.features.favorites.data.api.FavoritesApi
import com.leliukh.labelmanager.features.favorites.data.db.FavoritesDatabase
import com.leliukh.labelmanager.features.favorites.data.repository.FavoritesRepositoryImpl
import com.leliukh.labelmanager.features.favorites.data.worker.WorkManagerFavoritesSyncScheduler
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesRepository
import com.leliukh.labelmanager.features.favorites.domain.repository.FavoritesSyncScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val DATABASE_NAME = "favorites.db"

/**
 * Bindings of the favorites feature.
 *
 * The database holds changes the server has not seen yet, so it has no destructive fallback: a
 * schema change without a migration fails loudly instead of losing them.
 */
@Module
@InstallIn(SingletonComponent::class)
object FavoritesModule {

    @Provides
    @Singleton
    fun provideFavoritesDatabase(@ApplicationContext context: Context): FavoritesDatabase =
        Room.databaseBuilder(context, FavoritesDatabase::class.java, DATABASE_NAME).build()

    @Provides
    @Singleton
    fun provideFavoritesRepository(
        api: FavoritesApi,
        database: FavoritesDatabase,
    ): FavoritesRepository = FavoritesRepositoryImpl(api, database.favoritesDao())

    @Provides
    @Singleton
    fun provideFavoritesSyncScheduler(
        @ApplicationContext context: Context,
    ): FavoritesSyncScheduler = WorkManagerFavoritesSyncScheduler(context)
}
