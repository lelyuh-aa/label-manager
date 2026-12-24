package com.leliukh.labelmanager.features.activity.domain.repository

import androidx.paging.PagingData
import com.leliukh.labelmanager.core.network.domain.ApiError
import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.features.activity.domain.interactor.ActivityInteractor
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import com.leliukh.labelmanager.features.activity.domain.models.AlertCheckpoint
import com.leliukh.labelmanager.features.artist.domain.models.LabelSummary
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.domain.repository.LabelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Instant

/**
 * [ActivityRepository] over a list of events, newest first.
 */
public class FakeActivityRepository : ActivityRepository {

    public var events: List<ActivityEvent> = emptyList()

    override fun events(): Flow<PagingData<ActivityEvent>> = flowOf(PagingData.from(events))

    /** Cursors of the loaded pages. */
    public val cursors: MutableList<String?> = mutableListOf()

    /** Page whose loading fails, counted from 0; null when none does. */
    public var failingPage: Int? = null

    /** Answer to marking one event read; null marks it. */
    public var markReadFailure: ApiResult.Failure? = null

    override suspend fun page(cursor: String?, limit: Int): ApiResult<ActivityPage> {
        cursors += cursor
        val start = cursor?.toInt() ?: 0
        if (start / limit == failingPage) return ApiResult.Failure(ApiError.Network)
        return ApiResult.Success(
            ActivityPage(
                events = events.drop(start).take(limit),
                nextCursor = (start + limit).takeIf { it < events.size }?.toString(),
                unreadCount = events.count { !it.isRead },
            ),
        )
    }

    override suspend fun markAllRead(): ApiResult<Unit> {
        events = events.map { it.copy(isRead = true) }
        return ApiResult.Success(Unit)
    }

    override suspend fun markRead(eventId: String): ApiResult<Unit> {
        markReadFailure?.let { return it }
        events = events.map { if (it.id == eventId) it.copy(isRead = true) else it }
        return ApiResult.Success(Unit)
    }
}

/** [AlertRepository] in memory. */
public class FakeAlertRepository : AlertRepository {

    public val checkpoints: MutableMap<String, AlertCheckpoint> = mutableMapOf()

    override suspend fun checkpoint(labelId: String): AlertCheckpoint? = checkpoints[labelId]

    override suspend fun save(labelId: String, checkpoint: AlertCheckpoint) {
        checkpoints[labelId] = checkpoint
    }

    override suspend fun clear() {
        checkpoints.clear()
    }
}

/**
 * @param id event id
 * @param type what happened
 * @param at moment it happened
 * @param isRead whether it was read
 */
public fun testEvent(
    id: String,
    type: ActivityType = ActivityType.ArtistSold,
    at: String = "2026-10-26T10:00:00Z",
    isRead: Boolean = false,
): ActivityEvent = ActivityEvent(
    id = id,
    type = type,
    occurredAt = Instant.parse(at),
    artistId = "artist-$id",
    artistName = "Jonas Vermeulen",
    genre = Genre.Pop,
    counterparty = LabelSummary(id = "label-2", name = "Lagos Sound", countryCode = "NG"),
    amount = 1_600_000,
    previousAmount = null,
    valueBefore = 1_000_000,
    valueAfter = 1_370_000,
    isRead = isRead,
)

/**
 * @param labels the cached label the interactor refreshes
 * @return an [ActivityInteractor] over an empty feed
 */
public fun activityInteractor(labels: LabelRepository): ActivityInteractor =
    ActivityInteractor(FakeActivityRepository(), labels)
