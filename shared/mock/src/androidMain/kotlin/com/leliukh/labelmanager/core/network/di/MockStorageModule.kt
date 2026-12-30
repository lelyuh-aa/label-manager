package com.leliukh.labelmanager.core.network.di

import android.content.Context
import com.leliukh.labelmanager.backend.data.memory.FileSnapshotStorage
import com.leliukh.labelmanager.backend.data.memory.SnapshotStorage
import java.io.File
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

private const val BACKEND_SNAPSHOT = "mock-backend.json"

/**
 * Where Android keeps the snapshot of the in-process backend: under no-backup storage, so it is not
 * restored onto another device.
 */
public val mockStorageModule: Module = module {
    single { create(::buildSnapshotStorage) }
}

private fun buildSnapshotStorage(context: Context): SnapshotStorage =
    FileSnapshotStorage(File(context.noBackupFilesDir, BACKEND_SNAPSHOT).absolutePath)
