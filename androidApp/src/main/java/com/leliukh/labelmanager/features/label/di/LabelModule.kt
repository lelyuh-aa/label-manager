package com.leliukh.labelmanager.features.label.di

import com.leliukh.labelmanager.features.label.presentation.viewmodel.editlabel.EditLabelViewModel
import com.leliukh.labelmanager.features.label.presentation.viewmodel.labelready.LabelReadyViewModel
import com.leliukh.labelmanager.features.label.presentation.viewmodel.roster.RosterViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * Bindings of the label feature in the app: its screens.
 */
val labelModule = module {
    viewModel<RosterViewModel>()
    viewModel<EditLabelViewModel>()
    viewModel<LabelReadyViewModel>()
}
