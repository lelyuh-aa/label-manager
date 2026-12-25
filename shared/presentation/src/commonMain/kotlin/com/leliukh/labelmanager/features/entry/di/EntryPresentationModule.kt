package com.leliukh.labelmanager.features.entry.di

import com.leliukh.labelmanager.features.entry.presentation.viewmodel.EntryViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the entry feature.
 */
public val entryPresentationModule: Module = module {
    viewModel<EntryViewModel>()
}
