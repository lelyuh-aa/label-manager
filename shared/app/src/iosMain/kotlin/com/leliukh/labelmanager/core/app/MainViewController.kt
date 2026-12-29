package com.leliukh.labelmanager.core.app

import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.window.ComposeUIViewController
import com.leliukh.labelmanager.features.entry.presentation.screen.AppRoot
import platform.UIKit.UIViewController

/**
 * The whole app as one view controller: the shared [AppRoot], edge to edge. The Xcode project shows
 * it after [startLabelManager]. From Swift: `MainViewControllerKt.MainViewController()`.
 *
 * The screens keep themselves clear of the status bar, the home indicator and the keyboard, so the
 * SwiftUI view that hosts the controller must ignore the safe area.
 */
public fun MainViewController(): UIViewController = ComposeUIViewController {
    val controller = LocalUIViewController.current
    AppRoot(onThemeApplied = { themeMode, _ -> controller.applyThemeMode(themeMode) })
}
