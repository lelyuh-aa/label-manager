package com.leliukh.labelmanager.core.preferences.data

import kotlin.test.Test
import kotlin.test.assertTrue

class IosStorageFailureTest {

    @Test
    fun `a failure of okio files is a storage failure`() {
        assertTrue(okio.IOException("no such file").isStorageFailure())
    }

    @Test
    fun `a failure of kotlinx-io is a storage failure`() {
        assertTrue(kotlinx.io.IOException("no such file").isStorageFailure())
    }
}
