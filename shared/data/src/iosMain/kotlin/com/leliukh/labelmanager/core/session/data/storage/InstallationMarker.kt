package com.leliukh.labelmanager.core.session.data.storage

import androidx.datastore.core.IOException
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileProtectionCompleteUntilFirstUserAuthentication
import platform.Foundation.NSFileProtectionKey
import platform.Foundation.dataWithContentsOfFile

private const val CONTENT = "installed"

/**
 * A mark the app leaves once per installation. It goes when the app is deleted, unlike what the app
 * keeps in the Keychain.
 */
internal interface InstallationMarker {

    /**
     * @return whether this installation left the mark
     * @throws SecureItemLockedException when it did, but the device was not unlocked yet since its
     *   restart
     */
    fun isPresent(): Boolean

    /** Leaves the mark. */
    fun leave()
}

/**
 * [InstallationMarker] as a small file.
 *
 * It is not a flag in `NSUserDefaults`, because those answer "not set" both when there is no flag and
 * when iOS cannot read them before the first unlock, and they may keep that answer after it. The file
 * system is asked anew each time and tells the two apart: the file is visible before the first unlock,
 * but its content, protected until then, cannot be read.
 *
 * @param path where the file is; asked on every access, so a failure is not one of the app's start
 */
@OptIn(ExperimentalForeignApi::class)
internal class FileInstallationMarker(private val path: () -> String) : InstallationMarker {

    override fun isPresent(): Boolean {
        val file = path()
        if (!NSFileManager.defaultManager.fileExistsAtPath(file)) return false
        NSData.dataWithContentsOfFile(file)
            ?: throw SecureItemLockedException("The installation marker cannot be read yet")
        return true
    }

    override fun leave() {
        val isCreated = NSFileManager.defaultManager.createFileAtPath(
            path = path(),
            contents = CONTENT.encodeToByteArray().toNSData(),
            attributes = mapOf<Any?, Any?>(
                NSFileProtectionKey to NSFileProtectionCompleteUntilFirstUserAuthentication,
            ),
        )
        if (!isCreated) throw IOException("Cannot create the installation marker", null)
    }
}
