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

    /** Whether the secure storage refuses every call, e.g. while the device is locked. */
    var isFailing = false

    override fun read(): ByteArray? {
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
        if (isFailing) throw IOException("secure storage refused", null)
    }
}
