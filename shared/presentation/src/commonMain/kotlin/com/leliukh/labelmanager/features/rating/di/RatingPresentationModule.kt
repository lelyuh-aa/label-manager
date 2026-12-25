package com.leliukh.labelmanager.features.rating.di

import com.leliukh.labelmanager.features.rating.presentation.viewmodel.RatingViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the rating feature.
 */
public val ratingPresentationModule: Module = module {
    viewModel<RatingViewModel>()
}
