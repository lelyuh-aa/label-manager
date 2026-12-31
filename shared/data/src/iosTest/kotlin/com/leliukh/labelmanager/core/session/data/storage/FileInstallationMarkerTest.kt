package com.leliukh.labelmanager.core.session.data.storage

import androidx.datastore.core.IOException
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class)
class FileInstallationMarkerTest {

    private val path = "${NSTemporaryDirectory()}marker-${NSUUID().UUIDString}"

    @AfterTest
    fun deleteFile() {
        NSFileManager.defaultManager.removeItemAtPath(path, error = null)
    }

    @Test
    fun `there is no marker before it was left`() {
        assertFalse(FileInstallationMarker { path }.isPresent())
    }

    @Test
    fun `a marker is found by later starts`() {
        FileInstallationMarker { path }.leave()

        assertTrue(FileInstallationMarker { path }.isPresent())
    }

    @Test
    fun `a marker that cannot be created is a storage failure`() {
        assertFailsWith<IOException> { FileInstallationMarker { "$path/missing/marker" }.leave() }
    }
}
