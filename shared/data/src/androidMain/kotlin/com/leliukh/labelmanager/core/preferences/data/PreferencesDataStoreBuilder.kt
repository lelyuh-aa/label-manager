package com.leliukh.labelmanager.core.preferences.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile

/**
 * Builds a small preferences file. On the first read it takes over everything from the
 * `SharedPreferences` file of the same name that earlier versions of the app wrote, and deletes
 * that file. A file that cannot be parsed is replaced by empty preferences.
 *
 * @param context gives the location of the files
 * @param name the name of the preferences file, which is also the name of the old file
 * @return the store; only one may be active per [name]
 */
internal fun buildPreferencesDataStore(context: Context, name: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations = listOf(SharedPreferencesMigration(context, name)),
        produceFile = { context.preferencesDataStoreFile(name) },
    )
