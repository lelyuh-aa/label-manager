package com.leliukh.labelmanager.core.preferences.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.io.IOException

/**
 * Preferences in memory.
 *
 * @param initial what the file holds at first
 */
class FakePreferencesDataStore(
    initial: Preferences = emptyPreferences(),
) : DataStore<Preferences> {

    private val state = MutableStateFlow(initial)

    /** Whether reading the file fails. */
    var isReadFailing = false

    /** Whether writing the file fails. */
    var isWriteFailing = false

    override val data: Flow<Preferences> = state.map { preferences ->
        if (isReadFailing) throw IOException("read failed")
        preferences
    }

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        if (isWriteFailing) throw IOException("write failed")
        return transform(state.value).also { state.value = it }
    }
}
