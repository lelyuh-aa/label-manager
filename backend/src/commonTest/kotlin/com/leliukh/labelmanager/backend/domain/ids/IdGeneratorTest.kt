package com.leliukh.labelmanager.backend.domain.ids

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IdGeneratorTest {

    @Test
    fun `an id has the UUID version 4 format`() {
        val generator = IdGenerator(Random(1))
        val format = Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")

        repeat(100) { assertTrue(format.matches(generator.next())) }
    }

    @Test
    fun `a seeded generator always produces the same ids`() {
        val generator = IdGenerator(Random(4))

        assertEquals("89057608-b48c-451c-8ae7-a8b30fe9233f", generator.next())
        assertEquals("e08b5424-b5ea-4a2a-85a3-8b1d9f31fcf4", generator.next())
    }
}
