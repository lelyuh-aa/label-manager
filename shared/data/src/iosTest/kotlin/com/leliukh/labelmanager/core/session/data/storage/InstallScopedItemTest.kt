package com.leliukh.labelmanager.core.session.data.storage

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InstallScopedItemTest {

    private val marker = FakeInstallationMarker()
    private val session = "session".encodeToByteArray()

    @Test
    fun `the first access after an installation forgets what was left`() {
        val keychain = FakeSecureItem(content = session)

        assertNull(scoped(keychain).read())
        assertNull(keychain.content)
        assertTrue(marker.isLeft)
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
    fun `a device that is still locked keeps the item until it is unlocked`() {
        val keychain = FakeSecureItem()
        scoped(keychain).write(session)
        val nextStart = scoped(keychain)

        marker.isLocked = true
        keychain.isLocked = true
        assertFailsWith<SecureItemLockedException> { nextStart.read() }
        marker.isLocked = false
        keychain.isLocked = false

        assertContentEquals(session, nextStart.read())
    }

    @Test
    fun `a locked device is noticed even without an item`() {
        val keychain = FakeSecureItem()
        marker.leave()

        marker.isLocked = true

        assertFailsWith<SecureItemLockedException> { scoped(keychain).read() }
    }

    @Test
    fun `a marker that looks missing on a locked device does not delete the item`() {
        val keychain = FakeSecureItem(content = session)

        assertFailsWith<SecureItemLockedException> { scoped(UnreadableItem(keychain)).read() }

        assertContentEquals(session, keychain.content)
        assertFalse(marker.isLeft)
    }

    private fun scoped(item: SecureItem) = InstallScopedItem(item, marker)

    private class FakeInstallationMarker : InstallationMarker {

        var isLeft = false
            private set

        var isLocked = false

        override fun isPresent(): Boolean {
            if (isLeft && isLocked) throw SecureItemLockedException("not unlocked yet")
            return isLeft
        }

        override fun leave() {
            isLeft = true
        }
    }

    /** Refuses reads but not deletion, as the Keychain can before the first unlock. */
    private class UnreadableItem(item: SecureItem) : SecureItem by item {

        override fun read(): ByteArray? = throw SecureItemLockedException("not unlocked yet")
    }
}
