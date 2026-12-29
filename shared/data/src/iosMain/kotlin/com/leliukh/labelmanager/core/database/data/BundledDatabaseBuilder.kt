package com.leliukh.labelmanager.core.database.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.leliukh.labelmanager.shared.core.applicationSupportFolder

private const val DATABASES_FOLDER = "databases"

/**
 * Starts a builder of a database file on the bundled SQLite, the driver every database of the app
 * uses. The files are in the `databases` folder of Application Support.
 *
 * @param T the database
 * @param name the file name
 * @return the builder, for the settings that differ per database
 */
internal inline fun <reified T : RoomDatabase> bundledDatabaseBuilder(name: String): RoomDatabase.Builder<T> =
    Room.databaseBuilder<T>(name = databaseFile(name)).setDriver(BundledSQLiteDriver())

/** @return the path of the database file [name] */
internal fun databaseFile(name: String): String = "${applicationSupportFolder(DATABASES_FOLDER)}/$name"
