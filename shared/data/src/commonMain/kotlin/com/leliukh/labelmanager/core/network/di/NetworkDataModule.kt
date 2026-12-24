package com.leliukh.labelmanager.core.network.di

import com.leliukh.labelmanager.core.network.data.ApiEndpoint
import com.leliukh.labelmanager.core.network.data.ApiLogging
import com.leliukh.labelmanager.core.network.data.createApiClient
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

/**
 * Provides the API client. The [HttpClientEngine] and the [ApiEndpoint] come from the app's
 * `engineModule`, so switching between the in-process backend and a real server never touches this
 * code, and [ApiLogging] comes from the app as well.
 */
public val networkDataModule: Module = module {
    single { create(::buildHttpClient) }
}

private fun buildHttpClient(
    engine: HttpClientEngine,
    endpoint: ApiEndpoint,
    sessionRepository: SessionRepository,
    logging: ApiLogging,
): HttpClient = createApiClient(
    engine = engine,
    endpoint = endpoint,
    sessionRepository = sessionRepository,
    logger = logging.logger,
)
