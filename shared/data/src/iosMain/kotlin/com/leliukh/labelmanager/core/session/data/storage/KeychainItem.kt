package com.leliukh.labelmanager.core.session.data.storage

import androidx.datastore.core.IOException
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecInteractionNotAllowed
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

/**
 * A generic password item of the iOS Keychain, found by [service] and [account].
 *
 * The item can be read from the first unlock after a restart until the next restart, so work in the
 * background can read it too, and it never leaves the device: backups do not restore it onto
 * another one, like the Android Keystore. Every status other than success, and "not found" where
 * nothing was expected, throws DataStore's `IOException` with the `OSStatus`. For -25308, while the
 * device has not been unlocked yet, it is a [SecureItemLockedException].
 *
 * It has no unit test: iOS gives the Keychain only to an app, and Kotlin/Native tests run outside
 * one. What is built on it is tested with a fake [SecureItem]; the item itself is checked in the app
 * by signing in, restarting and reinstalling.
 *
 * @param service the item's service; together with [account] it names the item
 * @param account the item's account
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class KeychainItem(
    private val service: String,
    private val account: String,
) : SecureItem {

    override fun read(): ByteArray? = memScoped {
        val result = alloc<CFTypeRefVar>()
        val status = withItemQuery(kSecReturnData to kCFBooleanTrue, kSecMatchLimit to kSecMatchLimitOne) { query ->
            SecItemCopyMatching(query, result.ptr)
        }
        when (status) {
            errSecSuccess -> (CFBridgingRelease(result.value) as NSData).toByteArray()

            errSecItemNotFound -> null

            else -> throw failure("read", status)
        }
    }

    override fun write(content: ByteArray) {
        val data = content.toNSData()
        val updated = withItemQuery { query ->
            withDictionary(kSecValueData to data, kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly) {
                SecItemUpdate(query, it)
            }
        }
        if (updated == errSecSuccess) return
        if (updated != errSecItemNotFound) throw failure("update", updated)
        val added = withItemQuery(
            kSecValueData to data,
            kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
        ) { query ->
            SecItemAdd(query, null)
        }
        if (added != errSecSuccess) throw failure("add", added)
    }

    override fun delete() {
        val status = withItemQuery { query -> SecItemDelete(query) }
        if (status != errSecSuccess && status != errSecItemNotFound) throw failure("delete", status)
    }

    /** Runs [block] with a query for this item, plus [extra] entries. */
    private inline fun <T> withItemQuery(
        vararg extra: Pair<CFStringRef?, Any?>,
        block: (CFDictionaryRef?) -> T,
    ): T = withDictionary(
        kSecClass to kSecClassGenericPassword,
        kSecAttrService to service,
        kSecAttrAccount to account,
        *extra,
        block = block,
    )

    private fun failure(operation: String, status: Int): IOException {
        val message = "Keychain $operation of $service failed with OSStatus $status"
        return if (status == errSecInteractionNotAllowed) {
            SecureItemLockedException(message)
        } else {
            IOException(message, null)
        }
    }
}

/**
 * Runs [block] with a Core Foundation dictionary of [entries]. A value is either a Core Foundation
 * constant, passed as it is, or a Kotlin or Objective-C object such as a [String] or [NSData], which
 * is bridged. The dictionary keeps what it holds alive and is released afterwards.
 */
@OptIn(ExperimentalForeignApi::class)
private inline fun <T> withDictionary(
    vararg entries: Pair<CFStringRef?, Any?>,
    block: (CFDictionaryRef?) -> T,
): T {
    val dictionary = CFDictionaryCreateMutable(
        kCFAllocatorDefault,
        entries.size.convert(),
        kCFTypeDictionaryKeyCallBacks.ptr,
        kCFTypeDictionaryValueCallBacks.ptr,
    )
    try {
        entries.forEach { (key, value) ->
            if (value is CPointer<*>) {
                CFDictionaryAddValue(dictionary, key, value)
            } else {
                val bridged = CFBridgingRetain(value)
                CFDictionaryAddValue(dictionary, key, bridged)
                CFRelease(bridged)
            }
        }
        return block(dictionary)
    } finally {
        CFRelease(dictionary)
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun ByteArray.toNSData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.dataWithBytes(it.addressOf(0), size.convert()) }

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val result = ByteArray(length.toInt())
    if (result.isNotEmpty()) {
        result.usePinned { memcpy(it.addressOf(0), this@toByteArray.bytes, this@toByteArray.length) }
    }
    return result
}
