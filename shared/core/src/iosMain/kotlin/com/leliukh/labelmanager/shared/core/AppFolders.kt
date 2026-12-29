package com.leliukh.labelmanager.shared.core

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

/**
 * A folder of the app in Application Support, the place for files the app creates and the user never
 * sees. The folder and any missing parents are created.
 *
 * A file that is replaced by moving a new one over it loses a backup exclusion set on the file, so
 * the exclusion is set on the folder, which covers everything in it.
 *
 * @param name the folder's name inside Application Support
 * @param isExcludedFromBackup whether iCloud and computer backups leave the folder out
 * @return the absolute path of the folder
 * @throws IllegalStateException when the folder cannot be created or marked; the app cannot store
 *   anything then
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
public fun applicationSupportFolder(name: String, isExcludedFromBackup: Boolean = false): String = memScoped {
    val failure = alloc<ObjCObjectVar<NSError?>>()
    val fileManager = NSFileManager.defaultManager
    val root = fileManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = failure.ptr,
    ) ?: error("No Application Support folder: ${failure.value?.localizedDescription}")
    val folder: NSURL = checkNotNull(root.URLByAppendingPathComponent(name, isDirectory = true)) {
        "Invalid folder name: $name"
    }
    check(fileManager.createDirectoryAtURL(folder, withIntermediateDirectories = true, attributes = null, error = failure.ptr)) {
        "Cannot create $name: ${failure.value?.localizedDescription}"
    }
    if (isExcludedFromBackup) {
        check(folder.setResourceValue(NSNumber(bool = true), forKey = NSURLIsExcludedFromBackupKey, error = failure.ptr)) {
            "Cannot exclude $name from backup: ${failure.value?.localizedDescription}"
        }
    }
    checkNotNull(folder.path) { "No path for $name" }
}
