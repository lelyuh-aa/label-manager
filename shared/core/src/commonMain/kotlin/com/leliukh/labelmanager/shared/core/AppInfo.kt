package com.leliukh.labelmanager.shared.core

/** Facts about the installed app that only the app itself knows. */
public interface AppInfo {

    /** The version the user sees, e.g. "1.0.0-mock". */
    public val versionName: String
}
