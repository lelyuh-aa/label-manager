package com.leliukh.labelmanager.core.savedstate.presentation

import androidx.lifecycle.SavedStateHandle
import kotlin.enums.enumEntries
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Keeps an enum entry by its name: only Android's saved state accepts enums, the other
 * platforms reject them. Read it back with [getEnum] or [getEnumFlow].
 *
 * @param key where the name is stored
 * @param value the entry to keep
 */
internal fun <E : Enum<E>> SavedStateHandle.setEnum(key: String, value: E) {
    this[key] = value.name
}

/**
 * @param key where the name is stored
 * @param default the entry while nothing, or no known name, is stored
 * @return the stored entry
 */
internal inline fun <reified E : Enum<E>> SavedStateHandle.getEnum(key: String, default: E): E =
    enumByName(get<String>(key), default)

/**
 * @param key where the name is stored
 * @param default the entry while nothing, or no known name, is stored
 * @return the stored entry, following every change
 */
internal inline fun <reified E : Enum<E>> SavedStateHandle.getEnumFlow(key: String, default: E): Flow<E> =
    getStateFlow(key, default.name).map { name -> enumByName(name, default) }

/**
 * The entry with this name. A name that matches no entry, e.g. one stored before an entry was
 * renamed, gives [default] instead of failing.
 *
 * @param name a stored name
 * @param default the entry when [name] is null or matches no entry
 */
internal inline fun <reified E : Enum<E>> enumByName(name: String?, default: E): E =
    enumEntries<E>().firstOrNull { it.name == name } ?: default
