package com.leliukh.labelmanager.features.home.di

import com.leliukh.labelmanager.features.home.presentation.viewmodel.HomeViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the home feature.
 */
val homeModule = module {
    viewModel<HomeViewModel>()
}
