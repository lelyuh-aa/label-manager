package com.leliukh.labelmanager.core.session.di

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.dataStoreFile
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.TinkProtoKeysetFormat
import com.google.crypto.tink.aead.AeadConfig
import com.leliukh.labelmanager.core.session.data.models.SessionFileNO
import com.leliukh.labelmanager.core.session.data.models.SessionNO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Instant

/**
 * A backup brings back the app's files but never its keys in the Android Keystore, so after a
 * restore the session file and its key are there and nothing can decrypt them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SessionStorageRestoreTest {

    private val context = RuntimeEnvironment.getApplication()

    @Before
    fun registerTink() {
        AeadConfig.register()
    }

    @Test
    fun `a session restored without its master key reads as signed out`() = runTest {
        restoreFromAnotherInstallation()

        val store = buildSessionDataStore(context)

        assertEquals(SessionFileNO(), store.data.first())
    }

    @Test
    fun `signing in works after a restore`() = runTest {
        restoreFromAnotherInstallation()

        val store = buildSessionDataStore(context)
        store.updateData { file }

        assertEquals(file, store.data.first())
    }

    @OptIn(ExperimentalStdlibApi::class)
    private fun restoreFromAnotherInstallation() {
        val lostMasterKey = newKeyset().aead()
        val keyset = newKeyset()
        context.getSharedPreferences(KEYSET_PREFERENCES, Context.MODE_PRIVATE).edit(commit = true) {
            val encrypted = TinkProtoKeysetFormat.serializeEncryptedKeyset(keyset, lostMasterKey, ByteArray(0))
            putString(KEYSET_NAME, encrypted.toHexString())
        }
        context.dataStoreFile(SESSION_FILE).apply {
            parentFile?.mkdirs()
            writeBytes(keyset.aead().encrypt("{}".encodeToByteArray(), SESSION_FILE.encodeToByteArray()))
        }
    }

    private fun newKeyset(): KeysetHandle = KeysetHandle.generateNew(KeyTemplates.get("AES256_GCM"))

    private fun KeysetHandle.aead(): Aead = getPrimitive(RegistryConfiguration.get(), Aead::class.java)

    private val file = SessionFileNO(
        session = SessionNO(
            userId = "user-1",
            email = "producer@example.com",
            labelId = "label-1",
            accessToken = "access",
            accessTokenExpiresAt = Instant.parse("2026-10-25T12:00:00Z"),
            refreshToken = "refresh",
        ),
    )
}
