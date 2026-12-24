package com.leliukh.labelmanager.features.activity.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.leliukh.labelmanager.core.preferences.data.dataOrEmpty
import com.leliukh.labelmanager.core.preferences.data.editOrSkip
import com.leliukh.labelmanager.features.activity.domain.models.AlertCheckpoint
import com.leliukh.labelmanager.features.activity.domain.repository.AlertRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Instant

private val KEY_LABEL_ID = stringPreferencesKey("labelId")
private val KEY_REACHED_AT = longPreferencesKey("lastAlertedAtMillis")
private val KEY_RECENT_IDS = stringSetPreferencesKey("recentEventIds")

/**
 * [AlertRepository] in a small preferences file. It holds ids and a timestamp and nothing
 * personal, so it needs no encryption.
 *
 * Versions before favorite alerts stored the time only, for whoever was signed in. Such a value
 * counts for the label that asks for it.
 *
 * @param preferences the preferences file
 */
internal class AlertRepositoryImpl(
    private val preferences: DataStore<Preferences>,
) : AlertRepository {

    override suspend fun checkpoint(labelId: String): AlertCheckpoint? {
        val stored = preferences.dataOrEmpty.first()
        val reachedAt = stored[KEY_REACHED_AT] ?: return null
        if ((stored[KEY_LABEL_ID] ?: labelId) != labelId) return null
        return AlertCheckpoint(
            reachedAt = Instant.fromEpochMilliseconds(reachedAt),
            recentIds = stored[KEY_RECENT_IDS].orEmpty(),
        )
    }

    override suspend fun save(labelId: String, checkpoint: AlertCheckpoint) {
        preferences.editOrSkip {
            it[KEY_LABEL_ID] = labelId
            it[KEY_REACHED_AT] = checkpoint.reachedAt.toEpochMilliseconds()
            it[KEY_RECENT_IDS] = checkpoint.recentIds
        }
    }

    override suspend fun clear() {
        preferences.editOrSkip { it.clear() }
    }
}
