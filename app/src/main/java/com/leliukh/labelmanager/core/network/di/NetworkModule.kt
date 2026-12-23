package com.leliukh.labelmanager.core.network.di

import com.leliukh.labelmanager.BuildConfig
import com.leliukh.labelmanager.core.network.data.ApiEndpoint
import com.leliukh.labelmanager.core.network.data.createApiClient
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

/**
 * Provides the API client. The [HttpClientEngine] and the [ApiEndpoint] come from the
 * flavor's own `engineModule`, so switching between the in-process backend and a real server
 * never touches this code.
 */
val networkModule = module {
    single { create(::buildHttpClient) }
}

private fun buildHttpClient(
    engine: HttpClientEngine,
    endpoint: ApiEndpoint,
    sessionRepository: SessionRepository,
): HttpClient = createApiClient(
    engine = engine,
    endpoint = endpoint,
    sessionRepository = sessionRepository,
    isLoggingEnabled = BuildConfig.DEBUG,
)
