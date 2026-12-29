package com.leliukh.labelmanager.core.session.data.storage

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.IOException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.leliukh.labelmanager.core.session.data.models.SessionFileNO
import com.leliukh.labelmanager.core.session.data.repository.SessionRepositoryImpl
import com.leliukh.labelmanager.core.session.domain.repository.testSession
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class SecureSessionStorageTest {

    private val item = FakeSecureItem()

    @Test
    fun `an empty item reads as signed out`() = runTest {
        assertNull(repository().current())
    }

    @Test
    fun `a saved session is read back`() = runTest {
        repository().save(testSession())

        assertEquals(testSession(), repository().current())
    }

    @Test
    fun `a saved session survives a restart`() = runTest {
        repository().save(testSession())

        val afterRestart = repository()

        assertEquals(testSession(), afterRestart.current())
    }

    @Test
    fun `signing out leaves an empty session in the item`() = runTest {
        val repository = repository()
        repository.save(testSession())

        repository.clear()

        assertNull(repository().current())
    }

    @Test
    fun `content that is not a session reads as signed out`() = runTest {
        item.write("not a session".encodeToByteArray())

        assertNull(repository().current())
    }

    @Test
    fun `a refused read is reported as a storage failure`() = runTest {
        item.isFailing = true

        assertFailsWith<IOException> { repository().current() }
    }

    private fun TestScope.repository() = SessionRepositoryImpl(
        DataStoreFactory.create(
            storage = SecureSessionStorage(item),
            corruptionHandler = ReplaceFileCorruptionHandler { SessionFileNO() },
            scope = backgroundScope,
        ),
    )
}
