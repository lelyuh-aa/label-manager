package com.leliukh.labelmanager.core.network.di

import com.leliukh.labelmanager.backend.data.memory.FileSnapshotStorage
import com.leliukh.labelmanager.backend.data.memory.SnapshotStorage
import com.leliukh.labelmanager.shared.core.applicationSupportFolder
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

private const val BACKEND_FOLDER = "mock-backend"
private const val BACKEND_SNAPSHOT = "mock-backend.json"

/**
 * Where iOS keeps the snapshot of the in-process backend: a folder of its own in Application
 * Support, excluded from backup, so it is not restored onto another device, as on Android.
 */
public val mockStorageModule: Module = module {
    single { create(::buildSnapshotStorage) }
}

private fun buildSnapshotStorage(): SnapshotStorage = ApplicationSupportSnapshotStorage()

/**
 * The snapshot file, with its folder prepared on the first access. The dependency graph is built when
 * the app starts, which can be before the first unlock of the device, when iOS may refuse to change
 * the folder. A failure then is one of the request that needs the file, and the next one tries again.
 */
private class ApplicationSupportSnapshotStorage : SnapshotStorage {

    private val file by lazy {
        val folder = applicationSupportFolder(BACKEND_FOLDER, isExcludedFromBackup = true)
        FileSnapshotStorage("$folder/$BACKEND_SNAPSHOT")
    }

    override fun read(): String? = file.read()

    override fun write(content: String) = file.write(content)
}
