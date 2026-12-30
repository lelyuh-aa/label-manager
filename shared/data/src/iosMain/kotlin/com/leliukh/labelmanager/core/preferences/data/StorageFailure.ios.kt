package com.leliukh.labelmanager.core.preferences.data

internal actual fun Throwable.isStorageFailure(): Boolean =
    this is androidx.datastore.core.IOException ||
        this is okio.IOException ||
        this is kotlinx.io.IOException
