package com.leliukh.labelmanager.core.preferences.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.leliukh.labelmanager.shared.core.applicationSupportFolder
import okio.Path.Companion.toPath

private const val DATASTORE_FOLDER = "datastore"

/**
 * Builds a small preferences file in the `datastore` folder of Application Support, named as on
 * Android. A file that cannot be parsed is replaced by empty preferences. There is nothing to take
 * over from earlier versions, unlike on Android.
 *
 * @param name the name of the preferences file
 * @return the store; only one may be active per [name]
 */
internal fun buildPreferencesDataStore(name: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        produceFile = { "${applicationSupportFolder(DATASTORE_FOLDER)}/$name.preferences_pb".toPath() },
    )
