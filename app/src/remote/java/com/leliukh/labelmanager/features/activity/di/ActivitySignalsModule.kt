package com.leliukh.labelmanager.features.activity.di

import com.leliukh.labelmanager.features.activity.domain.repository.ActivitySignals
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Singleton

/**
 * `remote` flavor: the server cannot tell about new events yet, the periodic check finds them.
 */
@Module
@InstallIn(SingletonComponent::class)
object ActivitySignalsModule {

    @Provides
    @Singleton
    fun provideActivitySignals(): ActivitySignals = ActivitySignals { emptyFlow() }
}
