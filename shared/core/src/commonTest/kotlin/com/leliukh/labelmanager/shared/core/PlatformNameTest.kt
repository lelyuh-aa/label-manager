package com.leliukh.labelmanager.shared.core

import kotlin.test.Test
import kotlin.test.assertContains

class PlatformNameTest {

    @Test
    fun namesOneOfTheSupportedPlatforms() {
        assertContains(listOf("Android", "iOS"), platformName())
    }
}
