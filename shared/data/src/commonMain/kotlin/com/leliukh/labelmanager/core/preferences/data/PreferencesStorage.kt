package com.leliukh.labelmanager.core.preferences.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.io.IOException

/**
 * The preferences, or empty ones when the file cannot be read. Small preferences are not worth
 * failing for: the app goes on with the defaults.
 */
internal val DataStore<Preferences>.dataOrEmpty: Flow<Preferences>
    get() = data.catch { cause ->
        if (cause is IOException) emit(emptyPreferences()) else throw cause
    }

/**
 * Changes the preferences. A file that cannot be written loses the change and nothing else, so no
 * caller has to handle it.
 *
 * @param transform the change
 */
internal suspend fun DataStore<Preferences>.editOrSkip(transform: suspend (MutablePreferences) -> Unit) {
    try {
        edit(transform)
    } catch (_: IOException) {
        return
    }
}
