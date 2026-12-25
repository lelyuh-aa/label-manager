package com.leliukh.labelmanager.features.home.di

import com.leliukh.labelmanager.features.home.presentation.viewmodel.HomeViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the home feature.
 */
public val homePresentationModule: Module = module {
    viewModel<HomeViewModel>()
}
