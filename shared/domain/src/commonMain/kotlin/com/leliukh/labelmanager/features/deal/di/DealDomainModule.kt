package com.leliukh.labelmanager.features.deal.di

import com.leliukh.labelmanager.features.deal.domain.interactor.DealInteractor
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * Business rules of the deal feature.
 */
public val dealDomainModule: Module = module {
    single<DealInteractor>()
}
