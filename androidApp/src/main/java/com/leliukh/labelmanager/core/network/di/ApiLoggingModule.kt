package com.leliukh.labelmanager.core.network.di

import android.util.Log
import com.leliukh.labelmanager.BuildConfig
import com.leliukh.labelmanager.core.network.data.ApiLogging
import io.ktor.client.plugins.logging.Logger
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

private const val LOG_TAG = "LabelApi"

/**
 * Debug builds log the API requests to Logcat; release builds do not log them.
 */
val apiLoggingModule = module {
    single { create(::buildApiLogging) }
}

private fun buildApiLogging(): ApiLogging = ApiLogging(
    logger = if (BuildConfig.DEBUG) LogcatLogger else null,
)

private object LogcatLogger : Logger {
    override fun log(message: String) {
        Log.d(LOG_TAG, message)
    }
}
