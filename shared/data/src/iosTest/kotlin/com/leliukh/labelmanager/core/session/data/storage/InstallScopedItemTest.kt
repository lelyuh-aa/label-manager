package com.leliukh.labelmanager.core.session.data.storage

import androidx.datastore.core.IOException
import platform.Foundation.NSUserDefaults
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InstallScopedItemTest {

    private val suite = "com.leliukh.labelmanager.test.install-scoped-item"
    private val defaults = NSUserDefaults(suiteName = suite)
    private val session = "session".encodeToByteArray()

    @BeforeTest
    fun forgetMarker() = defaults.removeObjectForKey(MARKER)

    @AfterTest
    fun deleteDefaults() {
        defaults.removePersistentDomainForName(suite)
    }

    @Test
    fun `the first access after an installation forgets what was left`() {
        val keychain = FakeSecureItem(content = session)

        assertNull(scoped(keychain).read())
        assertNull(keychain.content)
        assertTrue(defaults.boolForKey(MARKER))
    }

    @Test
    fun `later starts of the same installation keep the item`() {
        val keychain = FakeSecureItem()
        scoped(keychain).write(session)

        val nextStart = scoped(keychain)

        assertContentEquals(session, nextStart.read())
    }

    @Test
    fun `a write on the first access is kept`() {
        val keychain = FakeSecureItem(content = "old".encodeToByteArray())

        scoped(keychain).write(session)

        assertContentEquals(session, keychain.content)
    }

    @Test
    fun `a device that is still locked keeps the item`() {
        val keychain = FakeSecureItem(content = session)

        assertFailsWith<IOException> { scoped(UnreadableItem(keychain)).read() }

        assertContentEquals(session, keychain.content)
        assertFalse(defaults.boolForKey(MARKER))
    }

    private fun scoped(item: SecureItem) = InstallScopedItem(item, defaults, MARKER)

    /** Refuses reads but not deletion, as the Keychain can before the first unlock. */
    private class UnreadableItem(item: SecureItem) : SecureItem by item {

        override fun read(): ByteArray? = throw IOException("not unlocked yet", null)
    }

    private companion object {
        const val MARKER = "marker"
    }
}
