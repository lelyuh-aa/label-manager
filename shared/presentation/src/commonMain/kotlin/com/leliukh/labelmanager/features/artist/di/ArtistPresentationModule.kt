package com.leliukh.labelmanager.features.artist.di

import com.leliukh.labelmanager.features.artist.presentation.viewmodel.details.ArtistViewModel
import com.leliukh.labelmanager.features.artist.presentation.viewmodel.edit.EditArtistViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the artist feature.
 */
public val artistPresentationModule: Module = module {
    viewModel<ArtistViewModel>()
    viewModel<EditArtistViewModel>()
}
