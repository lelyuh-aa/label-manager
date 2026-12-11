package com.leliukh.labelmanager.backend.api

import com.leliukh.labelmanager.backend.security.AccessClaims

/** Whether a live connection may be opened. */
sealed interface LiveAccess {

    /** @property claims who is connecting, and until when the connection is valid */
    data class Granted(val claims: AccessClaims) : LiveAccess

    /** @property response the documented error to answer with instead of connecting */
    data class Denied(val response: ApiResponse) : LiveAccess
}
