package com.leliukh.labelmanager.backend.testing

import kotlin.random.Random
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory

/**
 * A new empty directory in the system's temporary directory for one test. Call [delete] when the
 * test is over.
 */
class TemporaryDirectory {

    private val root =
        Path(SystemTemporaryDirectory, "label-manager-test-${Random.nextLong().toULong()}")

    init {
        SystemFileSystem.createDirectories(root)
    }

    /**
     * @param relativePath path inside the directory, `/`-separated; folders are not created
     * @return the absolute path of that file
     */
    fun file(relativePath: String): String =
        Path(root, *relativePath.split('/').toTypedArray()).toString()

    /**
     * @param relativePath folder inside the directory, empty for the directory itself
     * @return names of the files and folders in it
     */
    fun names(relativePath: String = ""): List<String> =
        SystemFileSystem.list(Path(file(relativePath))).map { it.name }.sorted()

    /** Deletes the directory with everything in it. */
    fun delete() = delete(root)

    private fun delete(path: Path) {
        if (SystemFileSystem.metadataOrNull(path)?.isDirectory == true) {
            SystemFileSystem.list(path).forEach(::delete)
        }
        SystemFileSystem.delete(path, mustExist = false)
    }
}
