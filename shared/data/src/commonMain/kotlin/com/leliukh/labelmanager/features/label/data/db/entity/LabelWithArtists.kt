package com.leliukh.labelmanager.features.label.data.db.entity

import androidx.room3.Embedded
import androidx.room3.Relation

/**
 * A cached label together with its artists, read in one transaction.
 *
 * @property label the label
 * @property artists its artists
 */
public data class LabelWithArtists(
    @Embedded val label: LabelEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["labelId"])
    val artists: List<ArtistEntity>,
)
