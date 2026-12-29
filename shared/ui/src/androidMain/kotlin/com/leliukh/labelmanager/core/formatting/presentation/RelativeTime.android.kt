package com.leliukh.labelmanager.core.formatting.presentation

import android.text.format.DateUtils
import kotlin.time.Instant

internal actual fun timeAgo(instant: Instant, now: Instant): String =
    DateUtils.getRelativeTimeSpanString(
        instant.toEpochMilliseconds(),
        now.toEpochMilliseconds(),
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()
