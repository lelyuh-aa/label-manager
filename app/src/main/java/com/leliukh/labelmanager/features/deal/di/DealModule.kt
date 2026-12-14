package com.leliukh.labelmanager.features.deal.di

import com.leliukh.labelmanager.features.deal.data.api.DealApi
import com.leliukh.labelmanager.features.deal.data.repository.DealRepositoryImpl
import com.leliukh.labelmanager.features.deal.domain.repository.DealRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Bindings of the deal feature.
 */
@Module
@InstallIn(SingletonComponent::class)
object DealModule {

    @Provides
    @Singleton
    fun provideDealRepository(api: DealApi): DealRepository = DealRepositoryImpl(api)
}
