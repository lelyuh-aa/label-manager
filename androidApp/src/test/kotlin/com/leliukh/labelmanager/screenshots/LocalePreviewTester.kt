package com.leliukh.labelmanager.screenshots

import com.github.takahirom.roborazzi.AndroidComposePreviewTester
import com.github.takahirom.roborazzi.ComposePreviewTester
import com.github.takahirom.roborazzi.ComposePreviewTester.TestParameter.JUnit4TestParameter.AndroidPreviewJUnit4TestParameter
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import java.util.Locale

/**
 * Roborazzi's preview tester, with the `locale` of a preview also set as the default locale while
 * it is captured.
 *
 * Roborazzi applies a preview's locale as a Robolectric qualifier, which changes the Android
 * configuration only. Compose Multiplatform resources and `DateUtils` read the default locale, so
 * without this a preview with `locale = "ru"` shows the shared texts in English.
 *
 * Everything else, private previews included, is the default tester's; the plugin passes
 * `includePrivatePreviews` on because `useScanOptionParametersInTester` is set.
 */
@OptIn(ExperimentalRoborazziApi::class)
class LocalePreviewTester private constructor(
    private val tester: AndroidComposePreviewTester,
) : ComposePreviewTester<AndroidPreviewJUnit4TestParameter> by tester {

    constructor() : this(AndroidComposePreviewTester())

    override fun test(testParameter: AndroidPreviewJUnit4TestParameter) {
        val locale = testParameter.preview.previewInfo.locale
        val defaultLocale = Locale.getDefault()
        if (locale.isNotEmpty()) Locale.setDefault(Locale.forLanguageTag(locale))
        try {
            tester.test(testParameter)
        } finally {
            Locale.setDefault(defaultLocale)
        }
    }
}
