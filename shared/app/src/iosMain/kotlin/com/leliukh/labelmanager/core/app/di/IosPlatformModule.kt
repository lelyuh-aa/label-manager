package com.leliukh.labelmanager.core.app.di

import com.leliukh.labelmanager.core.language.di.languagePlatformModule
import com.leliukh.labelmanager.core.session.di.sessionStorageModule
import com.leliukh.labelmanager.core.settings.di.settingsStorageModule
import com.leliukh.labelmanager.core.text.di.textPlatformModule
import com.leliukh.labelmanager.features.activity.di.activityStorageModule
import com.leliukh.labelmanager.features.favorites.di.favoritesStorageModule
import com.leliukh.labelmanager.features.label.di.labelStorageModule
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * The iOS implementations the shared modules bring: storage and the platform services of
 * presentation, as `androidPlatformModule` does for Android.
 */
internal val iosPlatformModule: Module = module {
    includes(
        sessionStorageModule,
        settingsStorageModule,
        activityStorageModule,
        favoritesStorageModule,
        labelStorageModule,
        textPlatformModule,
        languagePlatformModule,
    )
}
