package com.leliukh.labelmanager.core.language.presentation

import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

/**
 * [AppLanguageSettings] as the app's page in the Settings app, where iOS offers the language of an
 * app that has more than one. `UIPrefersShowingLanguageSettings` in `Info.plist` asks iOS to offer it also
 * on a phone with a single language. Choosing one restarts the app.
 */
internal class IosAppLanguageSettings : AppLanguageSettings {

    override val isAvailable: Boolean = true

    override fun open() {
        val url = NSURL(string = UIApplicationOpenSettingsURLString)
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}
