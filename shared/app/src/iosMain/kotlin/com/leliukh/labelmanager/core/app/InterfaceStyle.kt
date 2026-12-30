package com.leliukh.labelmanager.core.app

import com.leliukh.labelmanager.core.settings.domain.models.ThemeMode
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController

/**
 * Makes iOS draw what lies outside the Compose content, such as the status bar, in the palette the
 * user chose on the Profile tab: [ThemeMode.System] leaves the system's choice, the others override
 * it for the whole window.
 *
 * The window is overridden, not only this controller, because the status bar follows the root
 * controller of the window, which is SwiftUI's. Before the controller is in a window only the
 * controller is overridden; the window follows with the next change, at the latest when the stored
 * theme has been read.
 */
internal fun UIViewController.applyThemeMode(themeMode: ThemeMode) {
    val style = themeMode.toInterfaceStyle()
    overrideUserInterfaceStyle = style
    viewIfLoaded?.window?.overrideUserInterfaceStyle = style
}

internal fun ThemeMode.toInterfaceStyle(): UIUserInterfaceStyle = when (this) {
    ThemeMode.System -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified

    ThemeMode.Light -> UIUserInterfaceStyle.UIUserInterfaceStyleLight

    ThemeMode.Dark -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
}
