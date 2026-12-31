package com.leliukh.labelmanager.core.session.data.storage

import androidx.datastore.core.IOException

/**
 * A [SecureItem] in memory.
 *
 * @param content what the item holds at first
 */
class FakeSecureItem(content: ByteArray? = null) : SecureItem {

    /** What the item holds; null when nothing is stored. */
    var content: ByteArray? = content
        private set

    /** Whether every call fails. */
    var isFailing = false

    /** Whether the device was not unlocked yet since its restart, so every call is refused. */
    var isLocked = false

    /** How many times the item was read, refused reads included. */
    var readCount = 0
        private set

    override fun read(): ByteArray? {
        readCount++
        failIfRefused()
        return content
    }

    override fun write(content: ByteArray) {
        failIfRefused()
        this.content = content
    }

    override fun delete() {
        failIfRefused()
        content = null
    }

    private fun failIfRefused() {
        if (isLocked) throw SecureItemLockedException("not unlocked yet")
        if (isFailing) throw IOException("secure storage refused", null)
    }
}
