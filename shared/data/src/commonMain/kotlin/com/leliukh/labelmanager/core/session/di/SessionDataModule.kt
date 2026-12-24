package com.leliukh.labelmanager.core.session.di

import com.leliukh.labelmanager.core.session.data.repository.SessionRepositoryImpl
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

/**
 * The session repository. The platform's own module provides the file it works on.
 */
public val sessionDataModule: Module = module {
    single<SessionRepository> { create(::SessionRepositoryImpl) }
}
