package com.leliukh.labelmanager.backend.data.memory

import com.leliukh.labelmanager.backend.testing.TemporaryDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FileSnapshotStorageTest {

    private val folder = TemporaryDirectory()

    @AfterTest
    fun deleteFolder() = folder.delete()

    @Test
    fun `nothing is read before the first write`() {
        assertNull(FileSnapshotStorage(folder.file("store.json")).read())
    }

    @Test
    fun `a written snapshot is read back unchanged`() {
        val storage = FileSnapshotStorage(folder.file("store.json"))
        val content = """{"name":"Zürich – 東京 🎵"}"""

        storage.write(content)

        assertEquals(content, storage.read())
        assertEquals(content, FileSnapshotStorage(folder.file("store.json")).read())
    }

    @Test
    fun `a new snapshot replaces the old one and leaves no temporary file`() {
        val storage = FileSnapshotStorage(folder.file("store.json"))
        storage.write("a much longer first snapshot")

        storage.write("second")

        assertEquals("second", storage.read())
        assertEquals(listOf("store.json"), folder.names())
    }

    @Test
    fun `missing folders are created on the first write`() {
        val storage = FileSnapshotStorage(folder.file("one/two/store.json"))

        storage.write("content")

        assertEquals("content", storage.read())
        assertEquals(listOf("store.json"), folder.names("one/two"))
    }

    @Test
    fun `a temporary file left by a crashed write does not break the next one`() {
        FileSnapshotStorage(folder.file("store.json.tmp")).write("half a snapshot, never moved")
        val storage = FileSnapshotStorage(folder.file("store.json"))

        storage.write("complete")

        assertEquals("complete", storage.read())
        assertEquals(listOf("store.json"), folder.names())
    }
}
