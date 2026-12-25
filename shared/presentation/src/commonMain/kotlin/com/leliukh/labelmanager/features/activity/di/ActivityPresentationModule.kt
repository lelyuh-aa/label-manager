package com.leliukh.labelmanager.features.activity.di

import com.leliukh.labelmanager.features.activity.presentation.viewmodel.ActivityViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the activity feature.
 */
public val activityPresentationModule: Module = module {
    viewModel<ActivityViewModel>()
}
