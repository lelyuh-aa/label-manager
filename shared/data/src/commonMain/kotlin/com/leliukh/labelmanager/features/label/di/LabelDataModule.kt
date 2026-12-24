package com.leliukh.labelmanager.features.label.di

import com.leliukh.labelmanager.features.label.data.api.LabelApi
import com.leliukh.labelmanager.features.label.data.db.LabelDatabase
import com.leliukh.labelmanager.features.label.data.db.dao.LabelDao
import com.leliukh.labelmanager.features.label.data.repository.LabelRepositoryImpl
import com.leliukh.labelmanager.features.label.domain.repository.LabelRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single

/**
 * The API and the repository of the label feature.
 */
public val labelDataModule: Module = module {
    single<LabelApi>()
    single { create(::buildLabelDao) }
    single<LabelRepository> { create(::LabelRepositoryImpl) }
}

private fun buildLabelDao(database: LabelDatabase): LabelDao = database.labelDao()
