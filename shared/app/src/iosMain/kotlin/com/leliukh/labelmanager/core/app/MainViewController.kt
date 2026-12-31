package com.leliukh.labelmanager.core.app

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.window.ComposeUIViewController
import com.leliukh.labelmanager.features.activity.presentation.notification.OpenedAlerts
import com.leliukh.labelmanager.features.activity.presentation.notification.RequestNotificationPermission
import com.leliukh.labelmanager.features.entry.presentation.screen.AppRoot
import com.leliukh.labelmanager.features.entry.presentation.viewmodel.EntryViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import platform.UIKit.UIViewController

/**
 * The whole app as one view controller: the shared [AppRoot], edge to edge, whose Home asks for the
 * notification permission. The Xcode project shows it after [startLabelManager]. From Swift:
 * `MainViewControllerKt.MainViewController()`.
 *
 * A tapped notification about a favorite opens its artist, also when the tap started the app: it waits
 * in [OpenedAlerts] until this UI is there, and then in [EntryViewModel] until the session is known.
 *
 * The screens keep themselves clear of the status bar, the home indicator and the keyboard, so the
 * SwiftUI view that hosts the controller must ignore the safe area.
 */
public fun MainViewController(): UIViewController = ComposeUIViewController {
    val controller = LocalUIViewController.current
    val entryViewModel = koinViewModel<EntryViewModel>()
    val openedAlerts = koinInject<OpenedAlerts>()

    LaunchedEffect(entryViewModel, openedAlerts) {
        openedAlerts.alerts.collect(entryViewModel::openAlert)
    }

    AppRoot(
        onThemeApplied = { themeMode, _ -> controller.applyThemeMode(themeMode) },
        entryViewModel = entryViewModel,
        homePlatformContent = { RequestNotificationPermission() },
    )
}
