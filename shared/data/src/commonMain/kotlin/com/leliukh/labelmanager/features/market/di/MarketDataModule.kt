package com.leliukh.labelmanager.features.market.di

import com.leliukh.labelmanager.features.market.data.api.MarketApi
import com.leliukh.labelmanager.features.market.data.repository.MarketRepositoryImpl
import com.leliukh.labelmanager.features.market.domain.repository.MarketRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single

/**
 * The API and the repository of the market feature.
 */
public val marketDataModule: Module = module {
    single<MarketApi>()
    single<MarketRepository> { create(::MarketRepositoryImpl) }
}
