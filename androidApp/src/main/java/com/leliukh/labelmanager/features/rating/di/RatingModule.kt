package com.leliukh.labelmanager.features.rating.di

import com.leliukh.labelmanager.features.rating.presentation.viewmodel.RatingViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the rating feature.
 */
val ratingModule = module {
    viewModel<RatingViewModel>()
}
