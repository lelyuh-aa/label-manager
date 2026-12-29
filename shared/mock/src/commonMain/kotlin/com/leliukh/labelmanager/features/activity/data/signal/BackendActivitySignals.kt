package com.leliukh.labelmanager.features.activity.data.signal

import com.leliukh.labelmanager.backend.api.LabelBackend
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.activity.domain.repository.ActivitySignals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onSubscription

/**
 * [ActivitySignals] straight from the in-process backend.
 *
 * @param backend the in-process API
 * @param sessionRepository the signed-in label; events of other labels are left out
 */
internal class BackendActivitySignals(
    private val backend: LabelBackend,
    private val sessionRepository: SessionRepository,
) : ActivitySignals {

    override fun newEvents(): Flow<Unit> = flow {
        backend.newActivity
            .onSubscription { this@flow.emit(Unit) }
            .collect { labelIds ->
                if (sessionRepository.current()?.labelId in labelIds) emit(Unit)
            }
    }
}
