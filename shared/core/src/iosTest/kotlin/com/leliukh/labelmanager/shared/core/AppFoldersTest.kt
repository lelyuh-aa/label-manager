package com.leliukh.labelmanager.shared.core

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class AppFoldersTest {

    private val name = "app-folders-test"

    @AfterTest
    fun deleteFolder() {
        NSFileManager.defaultManager.removeItemAtPath(applicationSupportFolder(name), error = null)
    }

    @Test
    fun `the folder is created inside Application Support`() {
        val path = applicationSupportFolder(name)

        assertTrue(path.endsWith("/Application Support/$name"), path)
        assertTrue(NSFileManager.defaultManager.fileExistsAtPath(path))
    }

    @Test
    fun `a folder excluded from backup carries the flag`() {
        val url = NSURL.fileURLWithPath(applicationSupportFolder(name, isExcludedFromBackup = true))

        val values = url.resourceValuesForKeys(listOf(NSURLIsExcludedFromBackupKey), error = null)

        assertEquals(true, (values?.get(NSURLIsExcludedFromBackupKey) as? NSNumber)?.boolValue)
    }

    @Test
    fun `asking again for the same folder keeps it`() {
        val first = applicationSupportFolder(name)

        assertEquals(first, applicationSupportFolder(name))
    }
}
