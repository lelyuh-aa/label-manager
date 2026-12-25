package com.leliukh.labelmanager.features.label.di

import com.leliukh.labelmanager.features.label.presentation.viewmodel.editlabel.EditLabelViewModel
import com.leliukh.labelmanager.features.label.presentation.viewmodel.labelready.LabelReadyViewModel
import com.leliukh.labelmanager.features.label.presentation.viewmodel.roster.RosterViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/**
 * View models of the label feature.
 */
public val labelPresentationModule: Module = module {
    viewModel<RosterViewModel>()
    viewModel<EditLabelViewModel>()
    viewModel<LabelReadyViewModel>()
}
