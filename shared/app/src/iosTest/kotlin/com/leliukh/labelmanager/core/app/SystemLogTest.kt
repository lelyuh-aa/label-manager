package com.leliukh.labelmanager.core.app

import kotlin.test.Test

class SystemLogTest {

    @Test
    fun `a message with percent signs and other alphabets is logged without a crash`() {
        logToSystem("GET /listings?q=100%25 %@ %s Привет")
    }
}
