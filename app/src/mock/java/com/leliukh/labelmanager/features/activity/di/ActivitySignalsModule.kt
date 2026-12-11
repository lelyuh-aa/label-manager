package com.leliukh.labelmanager.features.activity.di

import com.leliukh.labelmanager.backend.api.LabelBackend
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.activity.data.signal.BackendActivitySignals
import com.leliukh.labelmanager.features.activity.domain.repository.ActivitySignals
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * `mock` flavor: the in-process backend tells about new events itself.
 */
@Module
@InstallIn(SingletonComponent::class)
object ActivitySignalsModule {

    @Provides
    @Singleton
    fun provideActivitySignals(
        backend: LabelBackend,
        sessionRepository: SessionRepository,
    ): ActivitySignals = BackendActivitySignals(backend, sessionRepository)
}
