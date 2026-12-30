package com.leliukh.labelmanager.core.network.di

import com.leliukh.labelmanager.core.app.logToSystem
import com.leliukh.labelmanager.core.network.data.ApiLogging
import io.ktor.client.plugins.logging.Logger
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

private const val LOG_TAG = "LabelApi"

/**
 * Debug builds log the API requests to the system log, which Xcode's console and the Console app
 * show; release builds do not log them.
 */
internal val apiLoggingModule: Module = module {
    single { create(::buildApiLogging) }
}

@OptIn(ExperimentalNativeApi::class)
private fun buildApiLogging(): ApiLogging = ApiLogging(
    logger = if (Platform.isDebugBinary) SystemLogLogger else null,
)

private object SystemLogLogger : Logger {
    override fun log(message: String) {
        logToSystem("$LOG_TAG: $message")
    }
}
