package com.leliukh.labelmanager.core.session.data.storage

import platform.Foundation.NSLock
import platform.Foundation.NSUserDefaults

/**
 * A [SecureItem] that lasts only as long as the app's installation.
 *
 * Keychain items stay on the device when the app is deleted, while the app's files and user
 * defaults go with it. Without this, a reinstalled app would start with the session of the old
 * installation: in `mock` mode one the fresh in-process backend has never issued, which shows Home
 * for a moment and then signs out. So the first access after an installation deletes the item and
 * leaves a marker in [defaults]; while the marker is there, the item is used as it is.
 *
 * Before the first unlock after a restart the marker may look missing although it is there, and the
 * Keychain may still allow a deletion. So the item is read before it is deleted: a device that is
 * still locked refuses the read, and the session is kept for the next access.
 *
 * The check runs on the first access, not when the object is made, so a Keychain failure reaches
 * DataStore like any other storage failure instead of failing the app's start.
 *
 * @param item the Keychain item
 * @param defaults where the marker is kept; deleted with the app
 * @param markerKey the key of the marker
 */
internal class InstallScopedItem(
    private val item: SecureItem,
    private val defaults: NSUserDefaults,
    private val markerKey: String,
) : SecureItem {

    private val lock = NSLock()

    private var isChecked = false

    override fun read(): ByteArray? {
        forgetPreviousInstallation()
        return item.read()
    }

    override fun write(content: ByteArray) {
        forgetPreviousInstallation()
        item.write(content)
    }

    override fun delete() {
        forgetPreviousInstallation()
        item.delete()
    }

    private fun forgetPreviousInstallation() {
        lock.lock()
        try {
            if (isChecked) return
            if (!defaults.boolForKey(markerKey)) {
                item.read()
                item.delete()
                defaults.setBool(true, forKey = markerKey)
            }
            isChecked = true
        } finally {
            lock.unlock()
        }
    }
}
