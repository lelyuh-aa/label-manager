package com.leliukh.labelmanager.backend.data.memory

/**
 * Where an [InMemoryBackendStore] keeps its snapshot between runs. Functions block, because the
 * store calls them on its IO dispatcher.
 */
interface SnapshotStorage {

    /** @return the stored snapshot, or null when none has been written yet */
    fun read(): String?

    /**
     * Replaces the stored snapshot. A failed or interrupted write must leave the previous snapshot
     * intact, so a crash never leaves half a snapshot behind.
     *
     * @param content the whole snapshot
     */
    fun write(content: String)
}
