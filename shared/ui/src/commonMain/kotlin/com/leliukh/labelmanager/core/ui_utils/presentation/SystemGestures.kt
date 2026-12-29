package com.leliukh.labelmanager.core.ui_utils.presentation

import androidx.compose.ui.Modifier

/**
 * Keeps the platform's own edge gestures away from this element, so a drag that starts near the
 * screen edge, e.g. on a slider thumb, moves the element instead of navigating back.
 *
 * On Android it excludes the element's bounds from the system back gesture. iOS has no system
 * gesture over the app's content here, so nothing changes there.
 */
internal expect fun Modifier.excludeFromSystemGestures(): Modifier
