package com.leliukh.labelmanager.features.rating.di

import com.leliukh.labelmanager.features.rating.data.api.RatingApi
import com.leliukh.labelmanager.features.rating.data.repository.RatingRepositoryImpl
import com.leliukh.labelmanager.features.rating.domain.repository.RatingRepository
import com.leliukh.labelmanager.features.rating.presentation.viewmodel.RatingViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the rating feature.
 */
val ratingModule = module {
    single<RatingApi>()
    single<RatingRepository> { create(::RatingRepositoryImpl) }
    viewModel<RatingViewModel>()
}
