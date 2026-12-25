package com.leliukh.labelmanager.features.auth.presentation.models

import com.leliukh.labelmanager.contract.dto.error.ErrorCodeDto
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.serverCode

/** An error shown in the banner of an auth form. */
public enum class AuthMessageVO {

    /** The email and password do not match an account. */
    WrongCredentials,

    /** The server could not be reached. */
    Network,

    /** Any other failure. */
    Generic,
}

/**
 * Maps a failed sign-in to the banner the user sees. A wrong email or password reads as one
 * error on purpose: telling which one was wrong would reveal which emails have an account.
 */
internal fun ApiError.toSignInMessage(): AuthMessageVO = when (serverCode) {
    ErrorCodeDto.INVALID_CREDENTIALS -> AuthMessageVO.WrongCredentials

    else -> toCommonMessage()
}

/**
 * Maps a failed sign-up to the banner the user sees. A taken email is shown on the email field
 * instead, see [isEmailTaken].
 */
internal fun ApiError.toSignUpMessage(): AuthMessageVO = toCommonMessage()

/** Whether the sign-up failed because the email already has an account. */
internal val ApiError.isEmailTaken: Boolean
    get() = serverCode == ErrorCodeDto.EMAIL_TAKEN

private fun ApiError.toCommonMessage(): AuthMessageVO = when (this) {
    ApiError.Network -> AuthMessageVO.Network

    else -> AuthMessageVO.Generic
}
