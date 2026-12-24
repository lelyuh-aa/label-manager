package com.leliukh.labelmanager.features.auth.di

import com.leliukh.labelmanager.features.auth.presentation.viewmodel.signin.SignInViewModel
import com.leliukh.labelmanager.features.auth.presentation.viewmodel.signup.SignUpViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the auth feature.
 */
val authModule = module {
    viewModel<SignInViewModel>()
    viewModel<SignUpViewModel>()
}
