package com.leliukh.labelmanager.features.activity.di

import com.leliukh.labelmanager.features.activity.data.signal.BackendActivitySignals
import com.leliukh.labelmanager.features.activity.domain.repository.ActivitySignals
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

/**
 * `mock` mode: the in-process backend tells about new events itself.
 */
public val mockActivityModule: Module = module {
    single<ActivitySignals> { create(::BackendActivitySignals) }
}
