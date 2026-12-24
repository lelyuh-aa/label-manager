package com.leliukh.labelmanager.features.artist.di

import com.leliukh.labelmanager.features.artist.data.api.ArtistApi
import com.leliukh.labelmanager.features.artist.data.repository.ArtistRepositoryImpl
import com.leliukh.labelmanager.features.artist.domain.repository.ArtistRepository
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single

/**
 * The API and the repository of the artist feature.
 */
public val artistDataModule: Module = module {
    single<ArtistApi>()
    single<ArtistRepository> { create(::ArtistRepositoryImpl) }
}
