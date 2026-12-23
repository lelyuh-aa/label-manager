package com.leliukh.labelmanager.features.label.di

import android.content.Context
import androidx.room.Room
import com.leliukh.labelmanager.features.label.data.api.LabelApi
import com.leliukh.labelmanager.features.label.data.db.LabelDatabase
import com.leliukh.labelmanager.features.label.data.db.dao.LabelDao
import com.leliukh.labelmanager.features.label.data.repository.LabelRepositoryImpl
import com.leliukh.labelmanager.features.label.domain.interactor.LabelInteractor
import com.leliukh.labelmanager.features.label.domain.repository.LabelRepository
import com.leliukh.labelmanager.features.label.presentation.viewmodel.editlabel.EditLabelViewModel
import com.leliukh.labelmanager.features.label.presentation.viewmodel.labelready.LabelReadyViewModel
import com.leliukh.labelmanager.features.label.presentation.viewmodel.roster.RosterViewModel
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.single
import org.koin.plugin.module.dsl.viewModel

private const val DATABASE_NAME = "label-cache.db"

/**
 * Bindings of the label feature.
 *
 * The database is only a cache of server data, so a schema change simply drops it: the next
 * refresh fills it again.
 */
val labelModule = module {
    single<LabelApi>()
    single { create(::buildLabelDatabase) }
    single { create(::buildLabelDao) }
    single<LabelRepository> { create(::LabelRepositoryImpl) }
    single<LabelInteractor>()
    viewModel<RosterViewModel>()
    viewModel<EditLabelViewModel>()
    viewModel<LabelReadyViewModel>()
}

private fun buildLabelDatabase(context: Context): LabelDatabase =
    Room.databaseBuilder(context, LabelDatabase::class.java, DATABASE_NAME)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

private fun buildLabelDao(database: LabelDatabase): LabelDao = database.labelDao()
