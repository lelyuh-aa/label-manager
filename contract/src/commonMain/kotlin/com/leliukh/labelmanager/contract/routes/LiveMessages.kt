package com.leliukh.labelmanager.contract.routes

/**
 * Text messages the server sends over [ApiRoutes.ACTIVITY_LIVE]. A message only says that something
 * changed; the client loads what it is. Clients skip messages they do not know.
 */
public object LiveMessages {

    /**
     * The caller's activity feed may have new events. Sent once when the server starts listening,
     * as events may have been missed before, and after every change.
     */
    public const val NEW_ACTIVITY: String = "NEW_ACTIVITY"
}
