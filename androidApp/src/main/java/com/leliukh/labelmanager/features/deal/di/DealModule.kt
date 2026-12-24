package com.leliukh.labelmanager.features.deal.di

import com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy.BuyViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the deal feature.
 */
val dealModule = module {
    viewModel<BuyViewModel>()
}
