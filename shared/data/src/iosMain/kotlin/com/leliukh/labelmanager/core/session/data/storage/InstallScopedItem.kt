package com.leliukh.labelmanager.core.session.data.storage

import platform.Foundation.NSLock

/**
 * A [SecureItem] that lasts only as long as the app's installation.
 *
 * Keychain items stay on the device when the app is deleted, while the app's files go with it.
 * Without this, a reinstalled app would start with the session of the old installation: in `mock`
 * mode one the fresh in-process backend has never issued, which shows Home for a moment and then
 * signs out. So the first access after an installation deletes the item and leaves the [marker];
 * while the marker is there, the item is used as it is.
 *
 * Before the first unlock after a restart every access is refused. The marker notices that state even
 * when there is no item the Keychain could refuse to read, so the app does not take a locked device
 * for a signed-out user. Should the marker look missing then, the item is still read before it is
 * deleted: the locked device refuses the read, and the session is kept for the next access.
 *
 * The check runs on the first access, not when the object is made, so a Keychain failure reaches
 * DataStore like any other storage failure instead of failing the app's start.
 *
 * @param item the Keychain item
 * @param marker tells whether this installation has used the item before
 */
internal class InstallScopedItem(
    private val item: SecureItem,
    private val marker: InstallationMarker,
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
            if (!marker.isPresent()) {
                item.read()
                item.delete()
                marker.leave()
            }
            isChecked = true
        } finally {
            lock.unlock()
        }
    }
}
