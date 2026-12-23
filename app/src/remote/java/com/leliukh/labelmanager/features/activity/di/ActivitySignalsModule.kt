package com.leliukh.labelmanager.features.activity.di

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.activity.data.api.LiveActivityApi
import com.leliukh.labelmanager.features.activity.data.signal.LiveActivitySignals
import com.leliukh.labelmanager.features.activity.domain.repository.ActivitySignals
import kotlinx.coroutines.flow.map
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

/**
 * `remote` flavor: the server tells about new events while the app is on screen.
 */
val activitySignalsModule = module {
    single { create(::buildActivitySignals) }
}

private fun buildActivitySignals(
    api: LiveActivityApi,
    sessionRepository: SessionRepository,
): ActivitySignals = LiveActivitySignals(
    connection = api,
    sessionRepository = sessionRepository,
    isAppOpen = ProcessLifecycleOwner.get().lifecycle.currentStateFlow
        .map { it.isAtLeast(Lifecycle.State.STARTED) },
)
