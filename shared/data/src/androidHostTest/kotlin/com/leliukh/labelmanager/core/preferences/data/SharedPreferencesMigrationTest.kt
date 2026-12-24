package com.leliukh.labelmanager.core.preferences.data

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.preferencesDataStoreFile
import com.leliukh.labelmanager.core.settings.data.repository.SettingsRepositoryImpl
import com.leliukh.labelmanager.core.settings.domain.models.AppSettings
import com.leliukh.labelmanager.core.settings.domain.models.ThemeMode
import com.leliukh.labelmanager.features.activity.data.storage.AlertRepositoryImpl
import com.leliukh.labelmanager.features.activity.domain.models.AlertCheckpoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import kotlin.time.Instant

/**
 * An update takes over the files earlier versions wrote, with the keys, the names and the real
 * migration of the app.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SharedPreferencesMigrationTest {

    private val context = RuntimeEnvironment.getApplication()
    private val reachedAt = Instant.parse("2026-10-26T10:00:00Z")

    @Test
    fun `settings written by an earlier version are kept and the old file is deleted`() = runTest {
        context.getSharedPreferences(SETTINGS, Context.MODE_PRIVATE).edit(commit = true) {
            putString("themeMode", "Dark")
            putBoolean("favoriteAlerts", false)
            putBoolean("saleAlerts", false)
            putBoolean("budgetHidden", true)
        }

        val store = buildPreferencesDataStore(context, SETTINGS)

        assertEquals(
            AppSettings(
                themeMode = ThemeMode.Dark,
                isFavoriteAlertsEnabled = false,
                isSaleAlertsEnabled = false,
                isBudgetHidden = true,
            ),
            SettingsRepositoryImpl(store).settings.first(),
        )
        assertFalse(oldFile(SETTINGS).exists())
        assertTrue(context.preferencesDataStoreFile(SETTINGS).exists())
    }

    @Test
    fun `a change after the update is not overwritten by the old values`() = runTest {
        context.getSharedPreferences(SETTINGS, Context.MODE_PRIVATE).edit(commit = true) {
            putString("themeMode", "Dark")
        }
        val repository = SettingsRepositoryImpl(buildPreferencesDataStore(context, SETTINGS))
        repository.settings.first()

        repository.setThemeMode(ThemeMode.Light)

        assertEquals(ThemeMode.Light, repository.settings.first().themeMode)
    }

    @Test
    fun `the alert checkpoint written by an earlier version is kept`() = runTest {
        context.getSharedPreferences(ALERTS, Context.MODE_PRIVATE).edit(commit = true) {
            putString("labelId", "label-1")
            putLong("lastAlertedAtMillis", reachedAt.toEpochMilliseconds())
            putStringSet("recentEventIds", setOf("e1", "e2"))
        }

        val repository = AlertRepositoryImpl(buildPreferencesDataStore(context, ALERTS))

        assertEquals(
            AlertCheckpoint(reachedAt, setOf("e1", "e2")),
            repository.checkpoint("label-1"),
        )
        assertNull(repository.checkpoint("label-2"))
        assertFalse(oldFile(ALERTS).exists())
    }

    @Test
    fun `the time alone, from a version before favorite alerts, is kept`() = runTest {
        context.getSharedPreferences(ALERTS, Context.MODE_PRIVATE).edit(commit = true) {
            putLong("lastAlertedAtMillis", reachedAt.toEpochMilliseconds())
        }

        val repository = AlertRepositoryImpl(buildPreferencesDataStore(context, ALERTS))

        assertEquals(AlertCheckpoint(reachedAt, emptySet()), repository.checkpoint("label-1"))
    }

    @Test
    fun `a new install starts with the defaults`() = runTest {
        val store = buildPreferencesDataStore(context, SETTINGS)

        assertEquals(AppSettings(), SettingsRepositoryImpl(store).settings.first())
    }

    @Test
    fun `a damaged file is replaced by the defaults`() = runTest {
        val file = context.preferencesDataStoreFile(SETTINGS)
        file.parentFile?.mkdirs()
        file.writeText("not a preferences file")

        val repository = SettingsRepositoryImpl(buildPreferencesDataStore(context, SETTINGS))

        assertEquals(AppSettings(), repository.settings.first())
        repository.setBudgetHidden(true)
        assertTrue(repository.settings.first().isBudgetHidden)
    }

    private fun oldFile(name: String) = File(context.dataDir, "shared_prefs/$name.xml")

    private companion object {
        const val SETTINGS = "settings"
        const val ALERTS = "sale-alerts"
    }
}
