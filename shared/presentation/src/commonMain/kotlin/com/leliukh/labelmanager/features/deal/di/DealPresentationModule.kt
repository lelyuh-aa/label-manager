package com.leliukh.labelmanager.features.deal.di

import com.leliukh.labelmanager.features.deal.presentation.viewmodel.buy.BuyViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the deal feature.
 */
public val dealPresentationModule: Module = module {
    viewModel<BuyViewModel>()
}
