package com.leliukh.labelmanager.core.ui_utils.presentation

import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.common_error_generic
import com.leliukh.labelmanager.shared.ui.resources.common_error_network
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.core.network.presentation.RequestError

/** A short message for a failed request that has no more specific explanation. */
internal val RequestError.messageRes: StringResource
    get() = when (this) {
        RequestError.Network -> Res.string.common_error_network

        RequestError.Generic -> Res.string.common_error_generic
    }
