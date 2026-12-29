package com.leliukh.labelmanager.core.language.presentation

/**
 * The system's setting for the language of this app. Each platform opens its own.
 */
public interface AppLanguageSettings {

    /** Whether the system has a language setting for this app; Android has one from 13 on. */
    public val isAvailable: Boolean

    /** Opens the system's language setting for this app; does nothing where there is none. */
    public fun open()
}
