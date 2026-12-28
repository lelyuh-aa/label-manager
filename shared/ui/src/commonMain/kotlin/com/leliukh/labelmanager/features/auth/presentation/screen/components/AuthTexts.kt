package com.leliukh.labelmanager.features.auth.presentation.screen.components

import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.auth_email_invalid
import com.leliukh.labelmanager.shared.ui.resources.auth_email_taken
import com.leliukh.labelmanager.shared.ui.resources.auth_error_credentials_message
import com.leliukh.labelmanager.shared.ui.resources.auth_error_credentials_title
import com.leliukh.labelmanager.shared.ui.resources.auth_error_generic_message
import com.leliukh.labelmanager.shared.ui.resources.auth_error_generic_title
import com.leliukh.labelmanager.shared.ui.resources.auth_error_network_message
import com.leliukh.labelmanager.shared.ui.resources.auth_error_network_title
import com.leliukh.labelmanager.shared.ui.resources.auth_password_rule_digit
import com.leliukh.labelmanager.shared.ui.resources.auth_password_rule_length
import com.leliukh.labelmanager.shared.ui.resources.auth_password_rule_letter
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.features.auth.presentation.models.AuthMessageVO
import com.leliukh.labelmanager.features.auth.presentation.models.EmailError
import com.leliukh.labelmanager.features.auth.presentation.viewmodel.signup.PasswordRule

/** Bold first line of the banner. */
internal val AuthMessageVO.titleRes: StringResource
    get() = when (this) {
        AuthMessageVO.WrongCredentials -> Res.string.auth_error_credentials_title

        AuthMessageVO.Network -> Res.string.auth_error_network_title

        AuthMessageVO.Generic -> Res.string.auth_error_generic_title
    }

/** Explanation below the title of the banner. */
internal val AuthMessageVO.messageRes: StringResource
    get() = when (this) {
        AuthMessageVO.WrongCredentials -> Res.string.auth_error_credentials_message

        AuthMessageVO.Network -> Res.string.auth_error_network_message

        AuthMessageVO.Generic -> Res.string.auth_error_generic_message
    }

/** The text under the email field. */
internal val EmailError.messageRes: StringResource
    get() = when (this) {
        EmailError.Invalid -> Res.string.auth_email_invalid

        EmailError.Taken -> Res.string.auth_email_taken
    }

/** What the requirement asks for. */
internal val PasswordRule.labelRes: StringResource
    get() = when (this) {
        PasswordRule.MinLength -> Res.string.auth_password_rule_length

        PasswordRule.Letter -> Res.string.auth_password_rule_letter

        PasswordRule.Digit -> Res.string.auth_password_rule_digit
    }
