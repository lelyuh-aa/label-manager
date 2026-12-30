package com.leliukh.labelmanager.core.app

import com.leliukh.labelmanager.shared.core.AppInfo
import platform.Foundation.NSBundle

/** Key in `Info.plist` of the version the user sees, with the build's suffix, e.g. "1.0.0-mock". */
private const val VERSION_NAME_KEY = "LabelManagerVersionName"

/** Key in `Info.plist` of the version alone, e.g. "1.0.0". */
private const val SHORT_VERSION_KEY = "CFBundleShortVersionString"

/**
 * [AppInfo] of this build, from its `Info.plist`.
 *
 * iOS allows only numbers in the version, so the Xcode project writes the version with the build's
 * suffix, as Android shows it, into a key of its own. The plain version is the fallback.
 *
 * @param bundle the app's bundle
 */
internal class BundleAppInfo(bundle: NSBundle = NSBundle.mainBundle) : AppInfo {

    override val versionName: String =
        (bundle.objectForInfoDictionaryKey(VERSION_NAME_KEY) as? String)
            ?: (bundle.objectForInfoDictionaryKey(SHORT_VERSION_KEY) as? String)
            ?: ""
}
