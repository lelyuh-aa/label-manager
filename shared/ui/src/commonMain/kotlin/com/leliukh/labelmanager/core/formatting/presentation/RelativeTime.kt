package com.leliukh.labelmanager.core.formatting.presentation

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.common_just_now
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * How long ago a moment was, in the device language, e.g. "12 min. ago"; "Just now" within
 * the last minute.
 *
 * @param instant the moment
 * @param now the current moment
 */
@Composable
internal fun relativeTime(instant: Instant, now: Instant): String =
    if (now - instant < 1.minutes) {
        stringResource(Res.string.common_just_now)
    } else {
        timeAgo(instant, now)
    }

/**
 * How long before [now] [instant] was, abbreviated in the device language and in whole minutes
 * at least, e.g. "12 min. ago".
 *
 * @param instant the moment
 * @param now the current moment
 */
internal expect fun timeAgo(instant: Instant, now: Instant): String
