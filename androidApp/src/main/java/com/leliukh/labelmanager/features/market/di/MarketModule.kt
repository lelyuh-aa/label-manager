package com.leliukh.labelmanager.features.market.di

import com.leliukh.labelmanager.features.market.presentation.viewmodel.createlisting.CreateListingViewModel
import com.leliukh.labelmanager.features.market.presentation.viewmodel.market.MarketViewModel
import com.leliukh.labelmanager.features.market.presentation.viewmodel.selectartist.SelectArtistViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the market feature.
 */
val marketModule = module {
    viewModel<MarketViewModel>()
    viewModel<SelectArtistViewModel>()
    viewModel<CreateListingViewModel>()
}
