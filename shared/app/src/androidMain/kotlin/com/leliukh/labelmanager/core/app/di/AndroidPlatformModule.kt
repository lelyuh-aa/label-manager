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
 * The Android implementations the shared modules bring: storage and the platform services of
 * presentation. They need the app's `Context`, which `androidContext` provides.
 */
public val androidPlatformModule: Module = module {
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
