package com.leliukh.labelmanager.core.session.data.storage

/**
 * One item in the platform's secure storage, such as a password item of the iOS Keychain. The
 * platform keeps its content encrypted and tied to the device.
 *
 * Each call blocks until the platform has answered. A failure of the storage throws DataStore's
 * `IOException`, so a DataStore built on the item handles it like a file it cannot read or write. On a
 * device that was not unlocked yet since its restart this is a [SecureItemLockedException].
 */
internal interface SecureItem {

    /** @return the content; null when nothing is stored */
    fun read(): ByteArray?

    /** Stores [content] in place of what was there. */
    fun write(content: ByteArray)

    /** Removes the item; nothing happens when there is none. */
    fun delete()
}
