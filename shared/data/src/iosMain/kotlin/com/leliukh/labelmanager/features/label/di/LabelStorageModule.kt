package com.leliukh.labelmanager.features.label.di

import com.leliukh.labelmanager.core.database.data.bundledDatabaseBuilder
import com.leliukh.labelmanager.features.label.data.db.LabelDatabase
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

private const val DATABASE_NAME = "label-cache.db"

/**
 * Where iOS keeps the label cache.
 *
 * The database is only a cache of server data, so a schema change simply drops it: the next
 * refresh fills it again.
 */
public val labelStorageModule: Module = module {
    single { create(::buildLabelDatabase) }
}

private fun buildLabelDatabase(): LabelDatabase =
    bundledDatabaseBuilder<LabelDatabase>(DATABASE_NAME)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
