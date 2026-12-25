package com.leliukh.labelmanager.features.favorites.di

import com.leliukh.labelmanager.features.favorites.presentation.viewmodel.FavoritesViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the favorites feature.
 */
public val favoritesPresentationModule: Module = module {
    viewModel<FavoritesViewModel>()
}
