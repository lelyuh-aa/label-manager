package com.leliukh.labelmanager.features.market.di

import com.leliukh.labelmanager.features.market.presentation.viewmodel.createlisting.CreateListingViewModel
import com.leliukh.labelmanager.features.market.presentation.viewmodel.market.MarketViewModel
import com.leliukh.labelmanager.features.market.presentation.viewmodel.selectartist.SelectArtistViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the market feature.
 */
public val marketPresentationModule: Module = module {
    viewModel<MarketViewModel>()
    viewModel<SelectArtistViewModel>()
    viewModel<CreateListingViewModel>()
}
