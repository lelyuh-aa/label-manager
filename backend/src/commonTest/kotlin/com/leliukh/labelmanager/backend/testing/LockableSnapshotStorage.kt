package com.leliukh.labelmanager.backend.testing

import com.leliukh.labelmanager.backend.data.memory.SnapshotStorage
import kotlinx.io.IOException

/**
 * A [SnapshotStorage] in memory that can refuse access, as a phone refuses its files before the
 * first unlock after a restart.
 */
class LockableSnapshotStorage : SnapshotStorage {

    /** Whether every access fails. */
    var isLocked = false

    /** The stored snapshot; null when none has been written yet. */
    var content: String? = null
        private set

    override fun read(): String? {
        failIfLocked()
        return content
    }

    override fun write(content: String) {
        failIfLocked()
        this.content = content
    }

    private fun failIfLocked() {
        if (isLocked) throw IOException("the device is locked")
    }
}
