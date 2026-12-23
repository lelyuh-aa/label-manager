package com.leliukh.labelmanager.features.profile.di

import com.leliukh.labelmanager.features.profile.presentation.viewmodel.ProfileViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the profile feature.
 */
val profileModule = module {
    viewModel<ProfileViewModel>()
}
