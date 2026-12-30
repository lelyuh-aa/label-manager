package com.leliukh.labelmanager.core.preferences.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Preferences in memory. A failing read or write throws DataStore's own `IOException`, as a real
 * store does, which on iOS is a class of its own.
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
        if (isReadFailing) throw IOException("read failed", null)
        preferences
    }

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        if (isWriteFailing) throw IOException("write failed", null)
        return transform(state.value).also { state.value = it }
    }
}
