package com.leliukh.labelmanager.features.activity.domain.repository

import androidx.paging.PagingData
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import kotlinx.coroutines.flow.Flow

/**
 * What happened to the user's label and its favorites: deals and listings, newest first. Events
 * of a kind this version of the app does not know are left out.
 */
public interface ActivityRepository {

    /** @return the events page by page */
    public fun events(): Flow<PagingData<ActivityEvent>>

    /**
     * @param cursor cursor of the page; null for the newest events
     * @param limit page size
     * @return one page of events, newest first, and the number of unread ones
     */
    public suspend fun page(cursor: String?, limit: Int): ApiResult<ActivityPage>

    /** Marks every event read. */
    public suspend fun markAllRead(): ApiResult<Unit>

    /** @param eventId the event to mark read */
    public suspend fun markRead(eventId: String): ApiResult<Unit>
}

/**
 * A page of the activity feed.
 *
 * @property events the events, newest first; can be empty before the last page when the app knows
 *   none of them
 * @property nextCursor cursor of the next page; null on the last one
 * @property unreadCount unread events across the whole feed
 */
public data class ActivityPage(
    val events: List<ActivityEvent>,
    val nextCursor: String?,
    val unreadCount: Int,
)
