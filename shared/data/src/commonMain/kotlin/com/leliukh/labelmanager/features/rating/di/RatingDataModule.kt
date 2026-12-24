package com.leliukh.labelmanager.features.rating.di

import com.leliukh.labelmanager.features.rating.data.api.RatingApi
import com.leliukh.labelmanager.features.rating.data.repository.RatingRepositoryImpl
import com.leliukh.labelmanager.features.rating.domain.repository.RatingRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single

/**
 * The API and the repository of the rating feature.
 */
public val ratingDataModule: Module = module {
    single<RatingApi>()
    single<RatingRepository> { create(::RatingRepositoryImpl) }
}
