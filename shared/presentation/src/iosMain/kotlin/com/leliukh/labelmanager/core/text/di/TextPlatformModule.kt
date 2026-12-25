package com.leliukh.labelmanager.core.text.di

import com.leliukh.labelmanager.core.text.presentation.IosTextCollation
import com.leliukh.labelmanager.core.text.presentation.TextCollation
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * The iOS text rules behind [TextCollation].
 */
public val textPlatformModule: Module = module {
    single<IosTextCollation>() bind TextCollation::class
}
