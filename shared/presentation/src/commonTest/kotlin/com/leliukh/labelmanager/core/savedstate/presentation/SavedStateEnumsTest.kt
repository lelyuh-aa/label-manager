package com.leliukh.labelmanager.core.savedstate.presentation

import androidx.lifecycle.SavedStateHandle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class SavedStateEnumsTest {

    private enum class Tab { First, Second }

    private val handle = SavedStateHandle()

    @Test
    fun `an entry is kept as its name`() {
        handle.setEnum("tab", Tab.Second)

        assertEquals("Second", handle.get<Any>("tab"))
        assertEquals(Tab.Second, handle.getEnum("tab", Tab.First))
    }

    @Test
    fun `nothing stored or an unknown name reads as the default`() {
        assertEquals(Tab.First, handle.getEnum("tab", Tab.First))

        handle["tab"] = "Renamed"

        assertEquals(Tab.First, handle.getEnum("tab", Tab.First))
    }

    @Test
    fun `the flow follows the stored entry`() = runTest {
        val tabs = handle.getEnumFlow("tab", Tab.First)
        assertEquals(Tab.First, tabs.first())

        handle.setEnum("tab", Tab.Second)

        assertEquals(Tab.Second, tabs.first())
    }
}
