package com.leliukh.labelmanager.features.profile.di

import com.leliukh.labelmanager.features.profile.presentation.viewmodel.ProfileViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the profile feature.
 */
public val profilePresentationModule: Module = module {
    viewModel<ProfileViewModel>()
}
