package com.leliukh.labelmanager.core.network.presentation

import com.leliukh.labelmanager.core.network.domain.ApiError

/**
 * Why a request failed, as far as the user is told when there is no more specific explanation.
 * Each UI words it itself.
 */
public enum class RequestError {

    /** The server could not be reached. */
    Network,

    /** Any other failure. */
    Generic,
}

/** What the user is told about this failure when nothing more specific applies. */
internal fun ApiError.toRequestError(): RequestError = when (this) {
    ApiError.Network -> RequestError.Network

    else -> RequestError.Generic
}
