package com.leliukh.labelmanager.features.favorites.di

import android.content.Context
import com.leliukh.labelmanager.core.database.data.bundledDatabaseBuilder
import com.leliukh.labelmanager.features.favorites.data.db.FavoritesDatabase
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

private const val DATABASE_NAME = "favorites.db"

/**
 * Where Android keeps the favorites.
 *
 * The database holds changes the server has not seen yet, so it has no destructive fallback: a
 * schema change without a migration fails loudly instead of losing them.
 */
public val favoritesStorageModule: Module = module {
    single { create(::buildFavoritesDatabase) }
}

private fun buildFavoritesDatabase(context: Context): FavoritesDatabase =
    bundledDatabaseBuilder<FavoritesDatabase>(context, DATABASE_NAME).build()
