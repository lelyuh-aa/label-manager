package com.leliukh.labelmanager.features.activity.di

import com.leliukh.labelmanager.features.activity.data.api.ActivityApi
import com.leliukh.labelmanager.features.activity.data.api.LiveActivityApi
import com.leliukh.labelmanager.features.activity.data.repository.ActivityRepositoryImpl
import com.leliukh.labelmanager.features.activity.domain.repository.ActivityRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single

/**
 * The APIs and the repository of the activity feature.
 */
public val activityDataModule: Module = module {
    single<ActivityApi>()
    single<LiveActivityApi>()
    single<ActivityRepository> { create(::ActivityRepositoryImpl) }
}
