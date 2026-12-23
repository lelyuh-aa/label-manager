package com.leliukh.labelmanager.features.deal.di

import com.leliukh.labelmanager.features.deal.data.api.DealApi
import com.leliukh.labelmanager.features.deal.data.repository.DealRepositoryImpl
import com.leliukh.labelmanager.features.deal.domain.interactor.DealInteractor
import com.leliukh.labelmanager.features.deal.domain.repository.DealRepository
import com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy.BuyViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the deal feature.
 */
val dealModule = module {
    single<DealApi>()
    single<DealRepository> { create(::DealRepositoryImpl) }
    single<DealInteractor>()
    viewModel<BuyViewModel>()
}
