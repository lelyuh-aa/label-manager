package com.leliukh.labelmanager.core.network.di

import com.leliukh.labelmanager.features.activity.di.activitySignalsModule
import org.koin.dsl.module

/**
 * `remote` flavor: the app talks to a server.
 */
val backendModule = module {
    includes(engineModule, activitySignalsModule)
}
