package com.leliukh.labelmanager.core.session.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.leliukh.labelmanager.core.session.data.models.SessionFileNO
import com.leliukh.labelmanager.core.session.data.storage.InstallScopedItem
import com.leliukh.labelmanager.core.session.data.storage.KeychainItem
import com.leliukh.labelmanager.core.session.data.storage.SecureSessionStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import platform.Foundation.NSUserDefaults

private const val KEYCHAIN_SERVICE = "com.leliukh.labelmanager.session"
private const val KEYCHAIN_ACCOUNT = "session"
private const val INSTALL_MARKER = "session.keychainOfThisInstallation"

/**
 * Where iOS keeps the session: one item of the Keychain, which encrypts it and keeps it on the
 * device. It is forgotten when the app is installed again.
 */
public val sessionStorageModule: Module = module {
    single { create(::buildSessionDataStore) }
}

/**
 * Content that is not a session is replaced by an empty session, which simply signs the user out,
 * as on Android.
 */
private fun buildSessionDataStore(): DataStore<SessionFileNO> = DataStoreFactory.create(
    storage = SecureSessionStorage(
        InstallScopedItem(
            item = KeychainItem(service = KEYCHAIN_SERVICE, account = KEYCHAIN_ACCOUNT),
            defaults = NSUserDefaults.standardUserDefaults,
            markerKey = INSTALL_MARKER,
        ),
    ),
    corruptionHandler = ReplaceFileCorruptionHandler { SessionFileNO() },
    scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
)
