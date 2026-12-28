package com.leliukh.labelmanager.features.home.presentation.models

import androidx.compose.ui.graphics.vector.ImageVector
import com.leliukh.labelmanager.shared.ui.resources.Res
import com.leliukh.labelmanager.shared.ui.resources.home_tab_activity
import com.leliukh.labelmanager.shared.ui.resources.home_tab_favorites
import com.leliukh.labelmanager.shared.ui.resources.home_tab_market
import com.leliukh.labelmanager.shared.ui.resources.home_tab_profile
import com.leliukh.labelmanager.shared.ui.resources.home_tab_roster
import org.jetbrains.compose.resources.StringResource
import com.leliukh.labelmanager.core.design_system.presentation.icons.AppIcons

/**
 * Tabs of the home screen, in navigation bar order.
 *
 * @property labelRes tab name
 * @property icon tab icon
 */
internal enum class HomeTab(val labelRes: StringResource, val icon: ImageVector) {
    Roster(Res.string.home_tab_roster, AppIcons.Users),
    Market(Res.string.home_tab_market, AppIcons.Swap),

    /** Shown only while every label fits; see [HomeTabScope.isFavoritesTabShown]. */
    Favorites(Res.string.home_tab_favorites, AppIcons.Star),

    Activity(Res.string.home_tab_activity, AppIcons.Bell),
    Profile(Res.string.home_tab_profile, AppIcons.Profile),
}

/** What a tab knows about the home around it. */
internal interface HomeTabScope {

    /**
     * Whether the Favorites tab is in the navigation bar; when it is not, Market offers a way
     * to the Favorites screen instead.
     */
    val isFavoritesTabShown: Boolean
}
