package com.leliukh.labelmanager.features.activity.domain.interactor

import androidx.paging.PagingData
import com.leliukh.labelmanager.contract.routes.ApiQuery
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.network.domain.onSuccess
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.models.ActivityRead
import com.leliukh.labelmanager.features.activity.domain.repository.ActivityPage
import com.leliukh.labelmanager.features.activity.domain.repository.ActivityRepository
import com.leliukh.labelmanager.features.label.domain.repository.LabelRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

/**
 * The label's activity feed and its unread count.
 *
 * The unread count is shared app-wide so the navigation badge, the feed and the background
 * check all agree. A new event usually means a deal by a rival label, so a check that finds
 * more unread events also refreshes the cached roster.
 *
 * @param activityRepository the activity endpoints
 * @param labelRepository the cached label
 */
public class ActivityInteractor(
    private val activityRepository: ActivityRepository,
    private val labelRepository: LabelRepository,
) {

    private val mutableUnreadCount = MutableStateFlow(0)
    private val mutableReadIds = MutableStateFlow(emptySet<String>())
    private val isCountKnown = MutableStateFlow(false)
    private val mutableReads = MutableSharedFlow<ActivityRead>(extraBufferCapacity = Channel.UNLIMITED)

    /** Unread events as of the last check. */
    public val unreadCount: StateFlow<Int> = mutableUnreadCount.asStateFlow()

    /**
     * [unreadCount] once it was loaded for this account, for what outlives the app, such as the number
     * on its icon: until then it is not known, not 0.
     */
    public val knownUnreadCount: Flow<Int> = combine(isCountKnown, unreadCount) { isKnown, count ->
        count.takeIf { isKnown }
    }
        .filterNotNull()
        .distinctUntilChanged()

    /** What the server knows as read, as it happens; nothing is repeated to later collectors. */
    public val reads: Flow<ActivityRead> = mutableReads.asSharedFlow()

    /** Events marked read one by one, also those a loaded page still has as unread. */
    public val readIds: StateFlow<Set<String>> = mutableReadIds.asStateFlow()

    /** @return the events page by page */
    public fun events(): Flow<PagingData<ActivityEvent>> = activityRepository.events()

    /**
     * Loads the newest events and updates [unreadCount].
     *
     * @return the newest events
     */
    public suspend fun check(): ApiResult<ActivityPage> = newestPage(ApiQuery.DEFAULT_LIMIT)

    /**
     * Reads the feed back to a moment, however many pages that takes, and updates [unreadCount].
     *
     * @param since the moment, inclusive; null reads the newest page only
     * @return the events since then, newest first; a failure when any page could not be loaded
     */
    public suspend fun eventsSince(since: Instant?): ApiResult<List<ActivityEvent>> {
        val events = mutableListOf<ActivityEvent>()
        var result = newestPage(ApiQuery.MAX_LIMIT)
        while (true) {
            val page = when (result) {
                is ApiResult.Success -> result.data

                is ApiResult.Failure -> return result
            }
            events += page.events
            val oldest = events.lastOrNull()
            val isReached = since == null || (oldest != null && oldest.occurredAt < since)
            val cursor = page.nextCursor
            if (isReached || cursor == null) break
            result = activityRepository.page(cursor, ApiQuery.MAX_LIMIT)
        }
        return ApiResult.Success(events.filter { since == null || it.occurredAt >= since })
    }

    private suspend fun newestPage(limit: Int): ApiResult<ActivityPage> {
        val result = activityRepository.page(cursor = null, limit = limit)
        result.onSuccess { page ->
            if (page.unreadCount > mutableUnreadCount.value) labelRepository.refreshLabel()
            mutableUnreadCount.value = page.unreadCount
            isCountKnown.value = true
            if (page.unreadCount == 0) mutableReads.tryEmit(ActivityRead.All)
        }
        return result
    }

    /**
     * Marks one unread event read and takes it off [unreadCount]. It is in [readIds] at once and
     * leaves them again when the server could not be told.
     *
     * @param eventId the event
     */
    public suspend fun markRead(eventId: String): ApiResult<Unit> {
        if (eventId in mutableReadIds.value) return ApiResult.Success(Unit)
        mutableReadIds.update { it + eventId }
        val result = activityRepository.markRead(eventId)
        when (result) {
            is ApiResult.Success -> {
                mutableUnreadCount.update { (it - 1).coerceAtLeast(0) }
                mutableReads.tryEmit(ActivityRead.One(eventId))
            }

            is ApiResult.Failure -> mutableReadIds.update { it - eventId }
        }
        return result
    }

    /** Marks every event read and clears [unreadCount]. */
    public suspend fun markAllRead(): ApiResult<Unit> {
        val result = activityRepository.markAllRead()
        result.onSuccess {
            mutableUnreadCount.value = 0
            mutableReads.tryEmit(ActivityRead.All)
        }
        return result
    }

    /** Forgets what is known about the feed, after signing out: the next account has its own. */
    public fun forget() {
        isCountKnown.value = false
        mutableUnreadCount.value = 0
        mutableReadIds.value = emptySet()
    }
}
