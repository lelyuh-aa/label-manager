package com.leliukh.labelmanager.core.language.presentation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * [AppLanguageSettings] as the per-app language page of the system settings, Android 13 and newer.
 *
 * @param context the application context; the page opens in a task of its own
 */
internal class AndroidAppLanguageSettings(private val context: Context) : AppLanguageSettings {

    override val isAvailable: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    override fun open() {
        if (!isAvailable) return
        val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS)
            .setData(Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
