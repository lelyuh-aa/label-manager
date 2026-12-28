package com.leliukh.labelmanager.core.language.presentation

import android.app.Application
import android.content.Intent
import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AndroidAppLanguageSettingsTest {

    private val context = RuntimeEnvironment.getApplication()
    private val settings = AndroidAppLanguageSettings(context)

    @Test
    @Config(sdk = [33])
    fun `android 13 opens the language page of this app`() {
        assertTrue(settings.isAvailable)

        settings.open()

        val intent = shadowOf(context).nextStartedActivity
        assertEquals(Settings.ACTION_APP_LOCALE_SETTINGS, intent.action)
        assertEquals("package:${context.packageName}", intent.dataString)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test
    @Config(sdk = [32])
    fun `older versions have no language page`() {
        assertFalse(settings.isAvailable)

        settings.open()

        assertNull(shadowOf(context).nextStartedActivity)
    }
}
