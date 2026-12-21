package com.leliukh.labelmanager.contract.dto.activity

import com.leliukh.labelmanager.contract.dto.artist.GenreDto
import com.leliukh.labelmanager.contract.dto.label.LabelSummaryDto
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.time.Instant

/**
 * Kind of an [ActivityEventDto], always from the point of view of the caller's label.
 *
 * The `ARTIST_` kinds are about the caller's own deals and listings, the `FAVORITE_` kinds about
 * other labels' artists in the caller's favorites.
 */
@Serializable(with = ActivityTypeDtoSerializer::class)
public enum class ActivityTypeDto {
    ARTIST_BOUGHT,
    ARTIST_SOLD,
    ARTIST_LISTED,
    ARTIST_UNLISTED,
    ARTIST_REPRICED,
    FAVORITE_LISTED,
    FAVORITE_SOLD,
    FAVORITE_UNLISTED,
    FAVORITE_REPRICED,

    /** A kind added to the API after this client was built; never sent by the server. */
    UNKNOWN,
}

/**
 * Reads a kind this client does not know as [ActivityTypeDto.UNKNOWN], so one new kind of event
 * does not make the whole page unreadable.
 */
internal object ActivityTypeDtoSerializer : KSerializer<ActivityTypeDto> {

    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("ActivityTypeDto", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: ActivityTypeDto) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): ActivityTypeDto {
        val name = decoder.decodeString()
        return ActivityTypeDto.entries.find { it.name == name } ?: ActivityTypeDto.UNKNOWN
    }
}

/**
 * Something that happened to the caller's label or to one of its favorites.
 *
 * @property id unique event id
 * @property type what happened
 * @property occurredAt moment it happened
 * @property artist the artist involved
 * @property counterparty the other label: the other side of the caller's deal, the label that
 * bought a favorite, or the label that listed, withdrew or repriced one; null for the caller's own
 * listings
 * @property amount money involved: the deal price or the asking price; the new asking price of a
 * price change
 * @property previousAmount the asking price before a price change; null for other events
 * @property valueBefore artist's market value before the caller's deal
 * @property valueAfter artist's market value after the caller's deal
 * @property isRead whether the event was marked read
 */
@Serializable
public data class ActivityEventDto(
    val id: String,
    val type: ActivityTypeDto,
    val occurredAt: Instant,
    val artist: ActivityArtistDto,
    val counterparty: LabelSummaryDto? = null,
    val amount: Long? = null,
    val previousAmount: Long? = null,
    val valueBefore: Long? = null,
    val valueAfter: Long? = null,
    val isRead: Boolean,
)

/**
 * The artist an [ActivityEventDto] is about, as they were when it happened.
 *
 * @property id unique artist id
 * @property firstName first name
 * @property lastName last name
 * @property genre playing genre
 */
@Serializable
public data class ActivityArtistDto(
    val id: String,
    val firstName: String,
    val lastName: String,
    val genre: GenreDto,
)

/**
 * Response of [com.leliukh.labelmanager.contract.routes.ApiRoutes.ACTIVITY].
 *
 * @property items events of this page, newest first
 * @property nextCursor value for the `cursor` query parameter of the next page; null on the
 * last page
 * @property unreadCount number of unread events across all pages
 */
@Serializable
public data class ActivityPageDto(
    val items: List<ActivityEventDto>,
    val nextCursor: String? = null,
    val unreadCount: Int,
)
