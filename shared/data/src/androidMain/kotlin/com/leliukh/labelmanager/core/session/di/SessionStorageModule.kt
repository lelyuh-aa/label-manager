package com.leliukh.labelmanager.core.session.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.FileStorage
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import com.leliukh.labelmanager.core.session.data.models.SessionFileNO
import com.leliukh.labelmanager.core.session.data.serializer.SessionFileSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException

internal const val SESSION_FILE = "session.json"
internal const val KEYSET_NAME = "session_keyset"
internal const val KEYSET_PREFERENCES = "session_keyset_prefs"
private const val MASTER_KEY_URI = "android-keystore://label_manager_session_key"
private const val KEY_TEMPLATE = "AES256_GCM"

/**
 * Where Android keeps the session: a DataStore file encrypted with Tink.
 */
public val sessionStorageModule: Module = module {
    single { create(::buildSessionDataStore) }
}

/**
 * The tokens never touch the disk in plain text. The file name is bound as associated data, which
 * stops a ciphertext from another file being swapped in. An unreadable file, e.g. one written with
 * a key that is lost, is replaced by an empty session, which simply signs the user out.
 */
internal fun buildSessionDataStore(context: Context): DataStore<SessionFileNO> {
    val serializer = AeadSerializer(
        aead = sessionAead(context),
        wrappedSerializer = SessionFileSerializer,
        associatedData = SESSION_FILE.encodeToByteArray(),
    )
    return DataStore.Builder(
        storage = FileStorage(serializer) { context.dataStoreFile(SESSION_FILE) },
        context = Dispatchers.IO + SupervisorJob(),
    )
        .setCorruptionHandler(ReplaceFileCorruptionHandler { SessionFileNO() })
        .build()
}

/**
 * The key of the session file: AES-256-GCM, kept in a Tink keyset that is itself encrypted by a
 * master key in the Android Keystore.
 *
 * The master key never leaves the device's Keystore and is deleted with the app, while a backup can
 * bring the keyset back. Such a keyset can never be decrypted again, and Tink reports it with an
 * exception on every start, so it is replaced by a new one. The app's backup rules leave the
 * session out; this covers backups made before them.
 */
private fun sessionAead(context: Context): Aead {
    AeadConfig.register()
    val keyset = try {
        readOrCreateKeyset(context)
    } catch (_: GeneralSecurityException) {
        replaceKeyset(context)
    } catch (_: ProviderException) {
        replaceKeyset(context)
    } catch (_: IOException) {
        replaceKeyset(context)
    }
    return keyset.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
}

private fun replaceKeyset(context: Context): KeysetHandle {
    context.deleteSharedPreferences(KEYSET_PREFERENCES)
    return readOrCreateKeyset(context)
}

private fun readOrCreateKeyset(context: Context): KeysetHandle = AndroidKeysetManager.Builder()
    .withSharedPref(context, KEYSET_NAME, KEYSET_PREFERENCES)
    .withKeyTemplate(KeyTemplates.get(KEY_TEMPLATE))
    .withMasterKeyUri(MASTER_KEY_URI)
    .build()
    .keysetHandle
