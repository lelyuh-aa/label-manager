package com.leliukh.labelmanager.features.activity.di

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.activity.data.api.LiveActivityApi
import com.leliukh.labelmanager.features.activity.data.signal.LiveActivitySignals
import com.leliukh.labelmanager.features.activity.domain.repository.ActivitySignals
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.map
import javax.inject.Singleton

/**
 * `remote` flavor: the server tells about new events while the app is on screen.
 */
@Module
@InstallIn(SingletonComponent::class)
object ActivitySignalsModule {

    @Provides
    @Singleton
    fun provideActivitySignals(
        api: LiveActivityApi,
        sessionRepository: SessionRepository,
    ): ActivitySignals = LiveActivitySignals(
        connection = api,
        sessionRepository = sessionRepository,
        isAppOpen = ProcessLifecycleOwner.get().lifecycle.currentStateFlow
            .map { it.isAtLeast(Lifecycle.State.STARTED) },
    )
}
