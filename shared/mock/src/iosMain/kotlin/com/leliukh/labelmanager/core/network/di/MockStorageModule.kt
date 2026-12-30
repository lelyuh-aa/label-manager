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

private fun buildSnapshotStorage(): SnapshotStorage = FileSnapshotStorage(
    "${applicationSupportFolder(BACKEND_FOLDER, isExcludedFromBackup = true)}/$BACKEND_SNAPSHOT",
)
