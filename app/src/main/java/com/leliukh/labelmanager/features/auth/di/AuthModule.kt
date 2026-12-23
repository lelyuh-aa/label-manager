package com.leliukh.labelmanager.features.auth.di

import com.leliukh.labelmanager.features.auth.data.api.AuthApi
import com.leliukh.labelmanager.features.auth.data.repository.AuthRepositoryImpl
import com.leliukh.labelmanager.features.auth.domain.interactor.AuthInteractor
import com.leliukh.labelmanager.features.auth.domain.repository.AuthRepository
import com.leliukh.labelmanager.features.auth.presentation.viewmodel.signin.SignInViewModel
import com.leliukh.labelmanager.features.auth.presentation.viewmodel.signup.SignUpViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the auth feature.
 */
val authModule = module {
    single<AuthApi>()
    single<AuthRepository> { create(::AuthRepositoryImpl) }
    single<AuthInteractor>()
    viewModel<SignInViewModel>()
    viewModel<SignUpViewModel>()
}
