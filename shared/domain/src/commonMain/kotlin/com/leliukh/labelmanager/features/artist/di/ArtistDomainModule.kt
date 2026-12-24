package com.leliukh.labelmanager.features.artist.di

import com.leliukh.labelmanager.features.artist.domain.interactor.ArtistInteractor
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * Business rules of the artist feature.
 */
public val artistDomainModule: Module = module {
    single<ArtistInteractor>()
}
