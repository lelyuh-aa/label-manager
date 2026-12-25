package com.leliukh.labelmanager.features.label.presentation.mapper

import com.leliukh.labelmanager.core.math.presentation.percentChange
import com.leliukh.labelmanager.core.text.presentation.TextCollation
import com.leliukh.labelmanager.core.text.presentation.matches
import com.leliukh.labelmanager.features.label.domain.models.Artist
import com.leliukh.labelmanager.features.label.domain.models.Genre
import com.leliukh.labelmanager.features.label.domain.models.STARTING_MARKET_VALUE
import com.leliukh.labelmanager.features.label.presentation.models.RosterArtistVO
import com.leliukh.labelmanager.features.label.presentation.models.RosterSectionVO

/**
 * Groups the roster by genre in playing order, keeping only artists whose name contains
 * [query]. The match ignores case and accents, so "theo" finds "Théo". Empty groups are left
 * out.
 *
 * @param query text typed into the search field
 * @param collation the language rules for matching and sorting names
 */
internal fun List<Artist>.toRosterSections(query: String, collation: TextCollation): List<RosterSectionVO> {
    val names = collation.comparator()
    val byGenre = filter { collation.matches(it.fullName, query) }
        .sortedWith(compareBy(names) { artist: Artist -> artist.lastName }
            .thenBy(names) { it.firstName })
        .groupBy { it.genre }
    return Genre.entries.mapNotNull { genre ->
        byGenre[genre]?.let { artists ->
            RosterSectionVO(genre = genre, artists = artists.map { it.toRosterArtistVO() })
        }
    }
}

internal fun Artist.toRosterArtistVO(): RosterArtistVO = RosterArtistVO(
    id = id,
    fullName = fullName,
    initials = initials,
    genre = genre,
    countryCode = countryCode,
    age = age,
    marketValue = marketValue,
    valueRisePercent = if (marketValue > STARTING_MARKET_VALUE) {
        percentChange(STARTING_MARKET_VALUE, marketValue)
    } else {
        null
    },
    askingPrice = listing?.askingPrice,
)

/** Letters for the avatar: the first name's initial and the last word of the last name's. */
internal val Artist.initials: String
    get() {
        val lastWord = lastName.trim().substringAfterLast(' ')
        return "${firstName.firstOrNull() ?: ""}${lastWord.firstOrNull() ?: ""}".uppercase()
    }

private val Artist.fullName: String
    get() = "$firstName $lastName"
