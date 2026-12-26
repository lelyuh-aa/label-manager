package com.leliukh.labelmanager.features.auth.presentation.screen.components

import androidx.annotation.StringRes
import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.features.auth.presentation.models.AuthMessageVO
import com.leliukh.labelmanager.features.auth.presentation.models.EmailError
import com.leliukh.labelmanager.features.auth.presentation.viewmodel.signup.PasswordRule

/** Bold first line of the banner. */
@get:StringRes
val AuthMessageVO.titleRes: Int
    get() = when (this) {
        AuthMessageVO.WrongCredentials -> R.string.auth_error_credentials_title

        AuthMessageVO.Network -> R.string.auth_error_network_title

        AuthMessageVO.Generic -> R.string.auth_error_generic_title
    }

/** Explanation below the title of the banner. */
@get:StringRes
val AuthMessageVO.messageRes: Int
    get() = when (this) {
        AuthMessageVO.WrongCredentials -> R.string.auth_error_credentials_message

        AuthMessageVO.Network -> R.string.auth_error_network_message

        AuthMessageVO.Generic -> R.string.auth_error_generic_message
    }

/** The text under the email field. */
@get:StringRes
val EmailError.messageRes: Int
    get() = when (this) {
        EmailError.Invalid -> R.string.auth_email_invalid

        EmailError.Taken -> R.string.auth_email_taken
    }

/** What the requirement asks for. */
@get:StringRes
val PasswordRule.labelRes: Int
    get() = when (this) {
        PasswordRule.MinLength -> R.string.auth_password_rule_length

        PasswordRule.Letter -> R.string.auth_password_rule_letter

        PasswordRule.Digit -> R.string.auth_password_rule_digit
    }
