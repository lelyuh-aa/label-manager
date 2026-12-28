package com.leliukh.labelmanager.features.entry.presentation.screen

import androidx.navigation3.runtime.NavKey
import io.github.classgraph.ClassGraph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationSavedStateTest {

    @Test
    fun `every route of the app is registered for saving the back stack`() {
        val routes = ClassGraph()
            .acceptPackages("com.leliukh.labelmanager")
            .enableClassInfo()
            .scan()
            .use { scan ->
                scan.getClassesImplementing(NavKey::class.java.name)
                    .filter { !it.isInterface && !it.isAbstract }
                    .names
            }
        val unregistered = routes.filter { route ->
            navigationSavedState.serializersModule.getPolymorphic(NavKey::class, route) == null
        }

        assertTrue("No routes found", routes.size > 1)
        assertEquals("Routes missing from navigationSavedState", emptyList<String>(), unregistered)
    }
}
