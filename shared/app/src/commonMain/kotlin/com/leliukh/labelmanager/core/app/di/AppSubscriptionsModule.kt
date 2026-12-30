package com.leliukh.labelmanager.core.app.di

import com.leliukh.labelmanager.core.app.AppSubscriptions
import com.leliukh.labelmanager.core.coroutines.di.ApplicationScope
import com.leliukh.labelmanager.features.activity.domain.interactor.AlertsInteractor
import com.leliukh.labelmanager.features.favorites.domain.interactor.FavoritesInteractor
import kotlinx.coroutines.CoroutineScope
import org.koin.core.annotation.Qualifier
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

/**
 * [AppSubscriptions] on the application scope.
 *
 * The Koin compiler plugin does not check qualifiers, so `AppSubscriptionsModuleTest` resolves the
 * scope at runtime: a qualifier that matches no definition fails there, not at the app's start.
 */
internal val appSubscriptionsModule: Module = module {
    single { create(::buildAppSubscriptions) }
}

private fun buildAppSubscriptions(
    favoritesInteractor: FavoritesInteractor,
    alertsInteractor: AlertsInteractor,
    @Qualifier(ApplicationScope::class) applicationScope: CoroutineScope,
): AppSubscriptions = AppSubscriptions(favoritesInteractor, alertsInteractor, applicationScope)
