package com.leliukh.labelmanager.features.activity.data.storage

import android.content.SharedPreferences
import androidx.core.content.edit
import com.leliukh.labelmanager.features.activity.domain.models.AlertCheckpoint
import com.leliukh.labelmanager.features.activity.domain.repository.AlertRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Instant

private const val KEY_LABEL_ID = "labelId"
private const val KEY_REACHED_AT = "lastAlertedAtMillis"
private const val KEY_RECENT_IDS = "recentEventIds"

/**
 * [AlertRepository] in a small preferences file. It holds ids and a timestamp and nothing
 * personal, so it needs no encryption.
 *
 * Versions before favorite alerts stored the time only, for whoever was signed in. Such a value
 * counts for the label that asks for it.
 *
 * @param preferences the preferences file
 */
class AlertRepositoryImpl(
    private val preferences: SharedPreferences,
) : AlertRepository {

    override suspend fun checkpoint(labelId: String): AlertCheckpoint? =
        withContext(Dispatchers.IO) {
            val storedLabelId = preferences.getString(KEY_LABEL_ID, labelId)
            val reachedAt = preferences.getLong(KEY_REACHED_AT, -1L)
            if (storedLabelId != labelId || reachedAt < 0) return@withContext null
            AlertCheckpoint(
                reachedAt = Instant.fromEpochMilliseconds(reachedAt),
                recentIds = preferences.getStringSet(KEY_RECENT_IDS, null).orEmpty().toSet(),
            )
        }

    override suspend fun save(labelId: String, checkpoint: AlertCheckpoint) {
        withContext(Dispatchers.IO) {
            preferences.edit(commit = true) {
                putString(KEY_LABEL_ID, labelId)
                putLong(KEY_REACHED_AT, checkpoint.reachedAt.toEpochMilliseconds())
                putStringSet(KEY_RECENT_IDS, checkpoint.recentIds)
            }
        }
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) { preferences.edit(commit = true) { clear() } }
    }
}
