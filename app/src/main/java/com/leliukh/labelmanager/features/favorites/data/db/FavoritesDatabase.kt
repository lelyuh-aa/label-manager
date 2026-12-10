package com.leliukh.labelmanager.features.favorites.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.leliukh.labelmanager.features.favorites.data.db.dao.FavoritesDao
import com.leliukh.labelmanager.features.favorites.data.db.entity.FavoriteEntity

/**
 * The user's favorites on the device. Unlike the label cache it holds changes the server has not
 * seen yet, so a schema change needs a real migration: dropping the tables would lose them.
 */
@Database(entities = [FavoriteEntity::class], version = 1)
abstract class FavoritesDatabase : RoomDatabase() {

    abstract fun favoritesDao(): FavoritesDao
}
