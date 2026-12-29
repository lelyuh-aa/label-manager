package com.leliukh.labelmanager.core.network.di

import com.leliukh.labelmanager.features.activity.di.mockActivityModule
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * The backend runs inside the app, from `:shared:mock`. iOS builds only the `mock` mode so far; the
 * choice of a remote server comes with phase 4c.
 */
internal val backendModule: Module = module {
    includes(mockNetworkModule, mockStorageModule, mockActivityModule)
}
