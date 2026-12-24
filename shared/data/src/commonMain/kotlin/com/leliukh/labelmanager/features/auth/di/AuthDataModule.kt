package com.leliukh.labelmanager.features.auth.di

import com.leliukh.labelmanager.features.auth.data.api.AuthApi
import com.leliukh.labelmanager.features.auth.data.repository.AuthRepositoryImpl
import com.leliukh.labelmanager.features.auth.domain.repository.AuthRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single

/**
 * The API and the repository of the auth feature.
 */
public val authDataModule: Module = module {
    single<AuthApi>()
    single<AuthRepository> { create(::AuthRepositoryImpl) }
}
