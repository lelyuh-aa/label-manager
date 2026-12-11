package com.leliukh.labelmanager.features.rating.di

import com.leliukh.labelmanager.features.rating.data.api.RatingApi
import com.leliukh.labelmanager.features.rating.data.repository.RatingRepositoryImpl
import com.leliukh.labelmanager.features.rating.domain.repository.RatingRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Bindings of the rating feature.
 */
@Module
@InstallIn(SingletonComponent::class)
object RatingModule {

    @Provides
    @Singleton
    fun provideRatingRepository(api: RatingApi): RatingRepository = RatingRepositoryImpl(api)
}
