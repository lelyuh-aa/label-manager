package com.leliukh.labelmanager.features.auth.di

import com.leliukh.labelmanager.features.auth.presentation.viewmodel.signin.SignInViewModel
import com.leliukh.labelmanager.features.auth.presentation.viewmodel.signup.SignUpViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the auth feature.
 */
public val authPresentationModule: Module = module {
    viewModel<SignInViewModel>()
    viewModel<SignUpViewModel>()
}
