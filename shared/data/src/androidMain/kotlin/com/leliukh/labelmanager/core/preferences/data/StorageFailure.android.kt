package com.leliukh.labelmanager.core.preferences.data

internal actual fun Throwable.isStorageFailure(): Boolean = this is java.io.IOException
