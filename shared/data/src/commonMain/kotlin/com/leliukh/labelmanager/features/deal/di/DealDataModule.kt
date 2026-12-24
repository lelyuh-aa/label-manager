package com.leliukh.labelmanager.features.deal.di

import com.leliukh.labelmanager.features.deal.data.api.DealApi
import com.leliukh.labelmanager.features.deal.data.repository.DealRepositoryImpl
import com.leliukh.labelmanager.features.deal.domain.repository.DealRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single

/**
 * The API and the repository of the deal feature.
 */
public val dealDataModule: Module = module {
    single<DealApi>()
    single<DealRepository> { create(::DealRepositoryImpl) }
}
