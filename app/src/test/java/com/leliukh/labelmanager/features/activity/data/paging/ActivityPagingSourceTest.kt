package com.leliukh.labelmanager.features.activity.data.paging

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.TestPager
import com.leliukh.labelmanager.core.network.data.ApiEndpoint
import com.leliukh.labelmanager.core.network.data.createApiClient
import com.leliukh.labelmanager.core.session.domain.repository.FakeSessionRepository
import com.leliukh.labelmanager.features.activity.data.api.ActivityApi
import com.leliukh.labelmanager.features.activity.domain.models.ActivityEvent
import com.leliukh.labelmanager.features.activity.domain.models.ActivityType
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityPagingSourceTest {

    @Test
    fun `favorite events are read and events of an unknown kind are left out`() = runTest {
        val page = load(
            event("e4", "FAVORITE_LISTED"),
            event("e3", "SOMETHING_NEW"),
            event("e2", "FAVORITE_SOLD"),
            event("e1", "FAVORITE_UNLISTED"),
            event("e0", "FAVORITE_REPRICED"),
            event("e-1", "ARTIST_REPRICED"),
        )

        assertEquals(
            listOf(
                "e4" to ActivityType.FavoriteListed,
                "e2" to ActivityType.FavoriteSold,
                "e1" to ActivityType.FavoriteUnlisted,
                "e0" to ActivityType.FavoriteRepriced,
                "e-1" to ActivityType.ArtistRepriced,
            ),
            page.data.map { it.id to it.type },
        )
    }

    @Test
    fun `a page of unknown events only still leads to the next page`() = runTest {
        val page = load(event("e1", "SOMETHING_NEW"))

        assertEquals(emptyList<String>(), page.data.map { it.id })
        assertEquals("c2", page.nextKey)
    }

    private suspend fun load(vararg events: String): PagingSource.LoadResult.Page<String, ActivityEvent> {
        val client = createApiClient(
            engine = MockEngine {
                respond(
                    content = """
                        {"items":[${events.joinToString()}],"nextCursor":"c2","unreadCount":1}
                    """.trimIndent(),
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
            endpoint = ApiEndpoint("http://label.test/"),
            sessionRepository = FakeSessionRepository(),
            isLoggingEnabled = false,
        )
        val pager = TestPager(PagingConfig(pageSize = 20), ActivityPagingSource(ActivityApi(client)))
        return pager.refresh() as PagingSource.LoadResult.Page
    }

    private fun event(id: String, type: String) = """
        {"id":"$id","type":"$type","occurredAt":"2026-10-26T10:00:00Z",
        "artist":{"id":"a1","firstName":"Aiko","lastName":"Tanaka","genre":"POP"},"isRead":false}
    """.trimIndent()
}
