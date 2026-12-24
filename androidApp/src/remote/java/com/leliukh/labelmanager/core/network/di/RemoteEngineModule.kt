package com.leliukh.labelmanager.core.network.di

import com.leliukh.labelmanager.BuildConfig
import com.leliukh.labelmanager.core.network.data.ApiEndpoint
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import java.util.concurrent.TimeUnit
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

private const val PING_INTERVAL_SECONDS = 20L

/**
 * `remote` flavor: real HTTP over OkHttp to the server at [BuildConfig.BASE_URL]. Pings find out when
 * the live connection is dead, e.g. after the network changed.
 */
val engineModule = module {
    single { create(::buildHttpClientEngine) }
    single { ApiEndpoint(baseUrl = BuildConfig.BASE_URL) }
}

private fun buildHttpClientEngine(): HttpClientEngine = OkHttp.create {
    config { pingInterval(PING_INTERVAL_SECONDS, TimeUnit.SECONDS) }
}
