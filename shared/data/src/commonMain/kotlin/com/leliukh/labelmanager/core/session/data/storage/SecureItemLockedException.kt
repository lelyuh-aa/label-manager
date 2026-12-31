package com.leliukh.labelmanager.core.session.data.storage

import androidx.datastore.core.IOException

/**
 * The secure storage refuses access because the device was not unlocked yet since its restart. iOS
 * can start an app in that state. Nothing is broken or lost: after the first unlock the same call
 * works.
 *
 * @param message what was refused
 */
internal class SecureItemLockedException(message: String) : IOException(message, null)
