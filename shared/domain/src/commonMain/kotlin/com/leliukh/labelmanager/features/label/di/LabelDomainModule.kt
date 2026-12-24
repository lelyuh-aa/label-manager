package com.leliukh.labelmanager.features.label.di

import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.single

/**
 * Business rules of the label feature.
 */
public val labelDomainModule: Module = module {
    single<LabelInteractor>()
}
