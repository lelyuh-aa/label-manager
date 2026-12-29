package com.leliukh.labelmanager.core.preferences.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.IOException
import kotlinx.coroutines.CancellationException
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StorageFailureTest {

    @Test
    fun `a failure DataStore reports is a storage failure`() {
        assertTrue(IOException("disk full", null).isStorageFailure())
        assertTrue(CorruptionException("unreadable", null).isStorageFailure())
    }

    @Test
    fun `a bug is not a storage failure`() {
        assertFalse(IllegalStateException("bug").isStorageFailure())
    }

    @Test
    fun `cancellation is not a storage failure`() {
        assertFalse(CancellationException("cancelled").isStorageFailure())
    }
}
