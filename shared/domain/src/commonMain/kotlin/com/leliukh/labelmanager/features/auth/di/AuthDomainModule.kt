package com.leliukh.labelmanager.features.auth.di

import com.leliukh.labelmanager.features.auth.domain.interactor.AuthInteractor
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * Business rules of the auth feature.
 */
public val authDomainModule: Module = module {
    single<AuthInteractor>()
}
