package com.leliukh.labelmanager.core.database.data

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

/**
 * Starts a builder of a database file on the bundled SQLite, the driver every database of the app
 * uses.
 *
 * @param T the database
 * @param context gives the location of the file
 * @param name the file name
 * @return the builder, for the settings that differ per database
 */
internal inline fun <reified T : RoomDatabase> bundledDatabaseBuilder(
    context: Context,
    name: String,
): RoomDatabase.Builder<T> = Room.databaseBuilder<T>(context, name).setDriver(BundledSQLiteDriver())
