package com.leliukh.labelmanager.features.market.di

import com.leliukh.labelmanager.features.market.data.api.MarketApi
import com.leliukh.labelmanager.features.market.data.repository.MarketRepositoryImpl
import com.leliukh.labelmanager.features.market.domain.interactor.MarketInteractor
import com.leliukh.labelmanager.features.market.domain.repository.MarketRepository
import com.leliukh.labelmanager.features.market.presentation.viewmodel.createlisting.CreateListingViewModel
import com.leliukh.labelmanager.features.market.presentation.viewmodel.market.MarketViewModel
import com.leliukh.labelmanager.features.market.presentation.viewmodel.selectartist.SelectArtistViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the market feature.
 */
val marketModule = module {
    single<MarketApi>()
    single<MarketRepository> { create(::MarketRepositoryImpl) }
    single<MarketInteractor>()
    viewModel<MarketViewModel>()
    viewModel<SelectArtistViewModel>()
    viewModel<CreateListingViewModel>()
}
