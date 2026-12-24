package com.leliukh.labelmanager.features.activity.domain.repository

import com.leliukh.labelmanager.features.activity.domain.models.AlertCheckpoint

/**
 * Remembers on the device which events were already announced, for one account at a time.
 */
public interface AlertRepository {

    /**
     * @param labelId the signed-in user's label
     * @return how far its events were announced; null before the first check of this account
     */
    public suspend fun checkpoint(labelId: String): AlertCheckpoint?

    /**
     * @param labelId the signed-in user's label
     * @param checkpoint how far its events were announced
     */
    public suspend fun save(labelId: String, checkpoint: AlertCheckpoint)

    /** Forgets the checkpoint, e.g. after signing out. */
    public suspend fun clear()
}
