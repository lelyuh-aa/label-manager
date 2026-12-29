package com.leliukh.labelmanager.core.app.di

import com.leliukh.labelmanager.core.app.AppSubscriptions
import com.leliukh.labelmanager.core.app.InteractorsFixture
import com.leliukh.labelmanager.core.coroutines.di.coroutinesModule
import org.koin.core.Koin
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull

/**
 * Resolves [appSubscriptionsModule] at runtime, because the Koin compiler plugin does not check
 * qualifiers.
 *
 * The graph is loaded into a plain [Koin] on purpose. The plugin treats every source file that starts
 * an application with Koin's application builders as the app's entry point and checks the whole
 * graph there, which fails for the part of the graph a test loads.
 */
class AppSubscriptionsModuleTest {

    @Test
    fun `the subscriptions get the application scope`() {
        val fixture = InteractorsFixture()
        val interactors = module {
            single { fixture.favoritesInteractor }
            single { fixture.alertsInteractor }
        }
        val koin = Koin().apply { loadModules(listOf(coroutinesModule, appSubscriptionsModule, interactors)) }

        assertNotNull(koin.getOrNull<AppSubscriptions>())
    }
}
