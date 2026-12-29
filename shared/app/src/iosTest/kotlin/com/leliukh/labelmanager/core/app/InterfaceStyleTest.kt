package com.leliukh.labelmanager.core.app

import com.leliukh.labelmanager.core.settings.domain.models.ThemeMode
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController
import kotlin.test.Test
import kotlin.test.assertEquals

class InterfaceStyleTest {

    @Test
    fun `the system theme leaves the style to iOS`() {
        assertEquals(UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified, ThemeMode.System.toInterfaceStyle())
    }

    @Test
    fun `a chosen theme overrides the style`() {
        assertEquals(UIUserInterfaceStyle.UIUserInterfaceStyleLight, ThemeMode.Light.toInterfaceStyle())
        assertEquals(UIUserInterfaceStyle.UIUserInterfaceStyleDark, ThemeMode.Dark.toInterfaceStyle())
    }

    @Test
    fun `a controller outside a window takes the style itself`() {
        val controller = UIViewController()

        controller.applyThemeMode(ThemeMode.Dark)

        assertEquals(UIUserInterfaceStyle.UIUserInterfaceStyleDark, controller.overrideUserInterfaceStyle)
    }
}
