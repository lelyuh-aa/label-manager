package com.leliukh.labelmanager.backend.data.memory

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

/**
 * [SnapshotStorage] in a single UTF-8 file. A snapshot is written to a temporary file next to it
 * and moved over the old one, so a crash never leaves a half-written file. Missing folders are
 * created on the first write.
 *
 * @param path path of the snapshot file
 */
public class FileSnapshotStorage(path: String) : SnapshotStorage {

    private val file = Path(path)
    private val temporary = Path(path + TEMPORARY_SUFFIX)

    override fun read(): String? {
        if (!SystemFileSystem.exists(file)) return null
        return SystemFileSystem.source(file).buffered().use { it.readString() }
    }

    override fun write(content: String) {
        file.parent?.let(SystemFileSystem::createDirectories)
        SystemFileSystem.sink(temporary).buffered().use { it.writeString(content) }
        SystemFileSystem.atomicMove(temporary, file)
    }

    private companion object {
        const val TEMPORARY_SUFFIX = ".tmp"
    }
}
