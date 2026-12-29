package com.leliukh.labelmanager.core.session.data.storage

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SingleProcessCoordinatorTest {

    private val coordinator = SingleProcessCoordinator()

    @Test
    fun `the version starts at zero and counts up`() = runTest {
        assertEquals(0, coordinator.getVersion())

        assertEquals(1, coordinator.incrementAndGetVersion())
        assertEquals(2, coordinator.incrementAndGetVersion())
        assertEquals(2, coordinator.getVersion())
    }

    @Test
    fun `trying the lock while it is held does not get it`() = runTest {
        val isLocked = coordinator.lock { coordinator.tryLock { it } }

        assertFalse(isLocked)
    }

    @Test
    fun `trying a free lock gets it and frees it again`() = runTest {
        assertTrue(coordinator.tryLock { it })

        assertTrue(coordinator.tryLock { it })
    }
}
