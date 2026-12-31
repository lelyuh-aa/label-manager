package com.leliukh.labelmanager.core.app.di

import com.leliukh.labelmanager.core.app.BackgroundCheck
import com.leliukh.labelmanager.core.app.InteractorsFixture
import com.leliukh.labelmanager.core.coroutines.di.coroutinesModule
import com.leliukh.labelmanager.core.session.domain.repository.SessionRepository
import org.koin.core.Koin
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull

/**
 * Resolves [backgroundCheckModule] at runtime, because the Koin compiler plugin does not check
 * qualifiers. It uses a plain [Koin] for the reason given at [AppSubscriptionsModuleTest].
 */
class BackgroundCheckModuleTest {

    @Test
    fun `the check gets the application scope`() {
        val fixture = InteractorsFixture()
        val dependencies = module {
            single<SessionRepository> { fixture.sessions }
            single { fixture.favoritesInteractor }
            single { fixture.alertsInteractor }
        }
        val koin = Koin().apply { loadModules(listOf(coroutinesModule, backgroundCheckModule, dependencies)) }

        assertNotNull(koin.getOrNull<BackgroundCheck>())
    }
}
