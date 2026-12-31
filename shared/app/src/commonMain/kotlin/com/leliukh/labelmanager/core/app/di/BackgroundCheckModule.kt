package com.leliukh.labelmanager.core.app.di

import com.leliukh.labelmanager.core.app.BackgroundCheck
import com.leliukh.labelmanager.core.coroutines.di.ApplicationScope
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import com.leliukh.labelmanager.features.activity.domain.interactor.AlertsInteractor
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import kotlinx.coroutines.CoroutineScope
import org.koin.core.annotation.Qualifier
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

/**
 * [BackgroundCheck] on the application scope, for the platform that needs it. As for
 * [appSubscriptionsModule], a test resolves the qualified scope: `BackgroundCheckModuleTest`.
 */
internal val backgroundCheckModule: Module = module {
    single { create(::buildBackgroundCheck) }
}

private fun buildBackgroundCheck(
    sessionRepository: SessionRepository,
    favoritesInteractor: FavoritesInteractor,
    alertsInteractor: AlertsInteractor,
    @Qualifier(ApplicationScope::class) applicationScope: CoroutineScope,
): BackgroundCheck = BackgroundCheck(sessionRepository, favoritesInteractor, alertsInteractor, applicationScope)
