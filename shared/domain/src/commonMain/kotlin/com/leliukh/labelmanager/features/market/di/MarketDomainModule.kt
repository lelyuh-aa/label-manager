package com.leliukh.labelmanager.features.market.di

import com.leliukh.labelmanager.features.market.domain.interactor.MarketInteractor
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * Business rules of the market feature.
 */
public val marketDomainModule: Module = module {
    single<MarketInteractor>()
}
