package com.leliukh.labelmanager.core.network.di

import com.leliukh.labelmanager.BuildConfig
import com.leliukh.labelmanager.core.network.data.ApiEndpoint
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

private const val PING_INTERVAL_SECONDS = 20L

/**
 * `remote` flavor: real HTTP over OkHttp to the server at [BuildConfig.BASE_URL]. Pings find out when
 * the live connection is dead, e.g. after the network changed.
 */
@Module
@InstallIn(SingletonComponent::class)
object RemoteEngineModule {

    @Provides
    @Singleton
    fun provideHttpClientEngine(): HttpClientEngine = OkHttp.create {
        config { pingInterval(PING_INTERVAL_SECONDS, TimeUnit.SECONDS) }
    }

    @Provides
    @Singleton
    fun provideApiEndpoint(): ApiEndpoint = ApiEndpoint(baseUrl = BuildConfig.BASE_URL)
}
