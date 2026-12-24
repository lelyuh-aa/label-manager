package com.leliukh.labelmanager.features.artist.di

import com.leliukh.labelmanager.features.artist.presentation.viewmodel.details.ArtistViewModel
import com.leliukh.labelmanager.features.artist.presentation.viewmodel.edit.EditArtistViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the artist feature.
 */
val artistModule = module {
    viewModel<ArtistViewModel>()
    viewModel<EditArtistViewModel>()
}
