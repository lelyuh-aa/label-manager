package com.leliukh.labelmanager.features.activity.di

import com.leliukh.labelmanager.features.activity.data.signal.BackendActivitySignals
import com.leliukh.labelmanager.features.activity.domain.repository.ActivitySignals
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

/**
 * `mock` flavor: the in-process backend tells about new events itself.
 */
val activitySignalsModule = module {
    single<ActivitySignals> { create(::BackendActivitySignals) }
}
