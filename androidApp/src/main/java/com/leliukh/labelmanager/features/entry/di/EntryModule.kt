package com.leliukh.labelmanager.features.entry.di

import com.leliukh.labelmanager.features.entry.presentation.viewmodel.EntryViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the entry feature.
 */
val entryModule = module {
    viewModel<EntryViewModel>()
}
