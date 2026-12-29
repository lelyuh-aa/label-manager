package com.leliukh.labelmanager.features.deal.presentation.navigation

import androidx.navigation3.runtime.NavKey
import com.leliukh.labelmanager.features.deal.presentation.models.DealDoneVO
import kotlinx.serialization.Serializable

/**
 * The moment after a purchase: the artist joins the label and the new market value is revealed.
 *
 * @property deal everything the moment shows, so it needs no loading
 */
@Serializable
internal data class DealDoneRoute(val deal: DealDoneVO) : NavKey
