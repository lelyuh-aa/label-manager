package com.leliukh.labelmanager.features.artist.di

import com.leliukh.labelmanager.features.artist.data.api.ArtistApi
import com.leliukh.labelmanager.features.artist.data.repository.ArtistRepositoryImpl
import com.leliukh.labelmanager.features.artist.domain.interactor.ArtistInteractor
import com.leliukh.labelmanager.features.artist.domain.repository.ArtistRepository
import com.leliukh.labelmanager.features.artist.presentation.viewmodel.details.ArtistViewModel
import com.leliukh.labelmanager.features.artist.presentation.viewmodel.edit.EditArtistViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the artist feature.
 */
val artistModule = module {
    single<ArtistApi>()
    single<ArtistRepository> { create(::ArtistRepositoryImpl) }
    single<ArtistInteractor>()
    viewModel<ArtistViewModel>()
    viewModel<EditArtistViewModel>()
}
