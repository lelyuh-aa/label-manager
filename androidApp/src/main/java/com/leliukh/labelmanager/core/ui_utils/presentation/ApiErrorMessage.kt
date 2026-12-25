package com.leliukh.labelmanager.core.ui_utils.presentation

import androidx.annotation.StringRes
import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.core.network.presentation.RequestError

/** A short message for a failed request that has no more specific explanation. */
@get:StringRes
val RequestError.messageRes: Int
    get() = when (this) {
        RequestError.Network -> R.string.common_error_network

        RequestError.Generic -> R.string.common_error_generic
    }
