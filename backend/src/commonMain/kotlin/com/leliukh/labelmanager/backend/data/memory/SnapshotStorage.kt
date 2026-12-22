package com.leliukh.labelmanager.backend.data.memory

/**
 * Where an [InMemoryBackendStore] keeps its snapshot between runs. Functions block, because the
 * store calls them on its IO dispatcher.
 */
public interface SnapshotStorage {

    /** @return the stored snapshot, or null when none has been written yet */
    public fun read(): String?

    /**
     * Replaces the stored snapshot. A failed or interrupted write must leave the previous snapshot
     * intact, so a crash never leaves half a snapshot behind.
     *
     * @param content the whole snapshot
     */
    public fun write(content: String)
}
