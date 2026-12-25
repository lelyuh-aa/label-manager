package com.leliukh.labelmanager.core.app

import com.leliukh.labelmanager.BuildConfig
import com.leliukh.labelmanager.shared.core.AppInfo

/** [AppInfo] of this build, from its `BuildConfig`. */
class BuildConfigAppInfo : AppInfo {

    override val versionName: String = BuildConfig.VERSION_NAME
}
