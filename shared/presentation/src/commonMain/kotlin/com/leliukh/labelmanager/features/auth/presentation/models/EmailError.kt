package com.leliukh.labelmanager.features.auth.presentation.models

/** What is wrong with the typed email, shown under the email field. */
public enum class EmailError {

    /** It is not a valid email address. */
    Invalid,

    /** An account with this email already exists. */
    Taken,
}
