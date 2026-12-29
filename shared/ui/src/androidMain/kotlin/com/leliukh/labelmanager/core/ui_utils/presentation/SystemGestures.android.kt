package com.leliukh.labelmanager.core.ui_utils.presentation

import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.Modifier

internal actual fun Modifier.excludeFromSystemGestures(): Modifier = systemGestureExclusion()
