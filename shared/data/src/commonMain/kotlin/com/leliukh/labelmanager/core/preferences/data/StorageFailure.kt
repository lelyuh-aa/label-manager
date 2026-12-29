package com.leliukh.labelmanager.core.preferences.data

/**
 * Whether this is a failure of the storage underneath, such as a file that cannot be read or
 * written, rather than a bug.
 *
 * On Android every I/O exception is a `java.io.IOException`. On iOS DataStore, its okio files and
 * `kotlinx-io` each have their own class, and none of them is a subclass of another, so a check for
 * one type misses the others.
 */
internal expect fun Throwable.isStorageFailure(): Boolean
