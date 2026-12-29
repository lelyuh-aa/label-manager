package com.leliukh.labelmanager.features.label.presentation.models

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.genre_name_electronic
import com.leliukh.labelmanager.shared.ui.resources.genre_name_hip_hop
import com.leliukh.labelmanager.shared.ui.resources.genre_name_pop
import com.leliukh.labelmanager.shared.ui.resources.genre_name_rock
import com.leliukh.labelmanager.shared.ui.resources.genre_short_electronic
import com.leliukh.labelmanager.shared.ui.resources.genre_short_hip_hop
import com.leliukh.labelmanager.shared.ui.resources.genre_short_pop
import com.leliukh.labelmanager.shared.ui.resources.genre_short_rock
import com.leliukh.labelmanager.shared.ui.resources.genre_title_electronic
import com.leliukh.labelmanager.shared.ui.resources.genre_title_hip_hop
import com.leliukh.labelmanager.shared.ui.resources.genre_title_pop
import com.leliukh.labelmanager.shared.ui.resources.genre_title_rock
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper
import com.leliukh.labelmanager.core.design_system.presentation.theme.ColorPair
import com.leliukh.labelmanager.features.label.domain.models.Genre

/** Short code of the genre shown on avatars, e.g. "POP". */
internal val Genre.shortLabelRes: StringResource
    get() = when (this) {
        Genre.Pop -> Res.string.genre_short_pop

        Genre.Rock -> Res.string.genre_short_rock

        Genre.HipHop -> Res.string.genre_short_hip_hop

        Genre.Electronic -> Res.string.genre_short_electronic
    }

/** Name of the genre, e.g. "Pop". */
internal val Genre.nameRes: StringResource
    get() = when (this) {
        Genre.Pop -> Res.string.genre_name_pop

        Genre.Rock -> Res.string.genre_name_rock

        Genre.HipHop -> Res.string.genre_name_hip_hop

        Genre.Electronic -> Res.string.genre_name_electronic
    }

/** Plural title of the genre for list sections, e.g. "Pop". */
internal val Genre.titleRes: StringResource
    get() = when (this) {
        Genre.Pop -> Res.string.genre_title_pop

        Genre.Rock -> Res.string.genre_title_rock

        Genre.HipHop -> Res.string.genre_title_hip_hop

        Genre.Electronic -> Res.string.genre_title_electronic
    }

/** Colors of the genre from the current theme. */
internal val Genre.colors: ColorPair
    @Composable
    @ReadOnlyComposable
    get() {
        val genres = AppThemeWrapper.colors.genres
        return when (this) {
            Genre.Pop -> genres.pop

            Genre.Rock -> genres.rock

            Genre.HipHop -> genres.hipHop

            Genre.Electronic -> genres.electronic
        }
    }
