package com.leliukh.labelmanager.core.network.di

import com.leliukh.labelmanager.features.activity.di.mockActivityModule
import org.koin.dsl.module

/**
 * `mock` flavor: the backend runs inside the app, from `:shared:mock`.
 */
val backendModule = module {
    includes(mockNetworkModule, mockStorageModule, mockActivityModule)
}
