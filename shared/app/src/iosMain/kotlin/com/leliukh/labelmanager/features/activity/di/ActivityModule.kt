package com.leliukh.labelmanager.features.activity.di

import com.leliukh.labelmanager.features.activity.domain.repository.AlertNotifier
import com.leliukh.labelmanager.features.activity.presentation.notification.AlertCenter
import com.leliukh.labelmanager.features.activity.presentation.notification.OpenedAlerts
import com.leliukh.labelmanager.features.activity.presentation.notification.SystemAlertNotifier
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single
import platform.UserNotifications.UNUserNotificationCenter

/**
 * Bindings of the activity feature on iOS. The notification center itself is not bound: Koin finds
 * definitions by their Kotlin class, which an Objective-C class does not have.
 */
internal val activityModule: Module = module {
    single { create(::buildAlertNotifier) }
    single<OpenedAlerts>()
    single { create(::buildAlertCenter) }
}

private fun buildAlertNotifier(): AlertNotifier =
    SystemAlertNotifier(UNUserNotificationCenter.currentNotificationCenter())

private fun buildAlertCenter(openedAlerts: OpenedAlerts): AlertCenter =
    AlertCenter(UNUserNotificationCenter.currentNotificationCenter(), openedAlerts)
