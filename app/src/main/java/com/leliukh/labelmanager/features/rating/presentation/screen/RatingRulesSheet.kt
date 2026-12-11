package com.leliukh.labelmanager.features.rating.presentation.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leliukh.labelmanager.R
import com.leliukh.labelmanager.core.design_system.presentation.components.button.AppButton
import com.leliukh.labelmanager.core.design_system.presentation.components.sheet.AppBottomSheet
import com.leliukh.labelmanager.core.design_system.presentation.icons.AppIcons
import com.leliukh.labelmanager.core.design_system.presentation.preview.PreviewSurface
import com.leliukh.labelmanager.core.design_system.presentation.preview.ThemePreviews
import com.leliukh.labelmanager.core.design_system.presentation.theme.AppThemeWrapper

/**
 * Explains what each rating counts, which deals do not count and how often the places change.
 *
 * @param onDismiss closes the sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatingRulesSheet(onDismiss: () -> Unit) {
    AppBottomSheet(onDismiss = onDismiss, title = stringResource(R.string.rating_rules_title)) {
        Rules(onDismiss = onDismiss)
    }
}

@Composable
private fun ColumnScope.Rules(onDismiss: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Rule(AppIcons.Trophy, R.string.rating_rules_overall_title, R.string.rating_rules_overall)

        Rule(AppIcons.Wallet, R.string.rating_net_worth, R.string.rating_rules_net_worth)

        Rule(AppIcons.TrendingUp, R.string.rating_rules_profit_title, R.string.rating_rules_profit)

        Rule(AppIcons.Swap, R.string.rating_activity, R.string.rating_rules_activity)

        Rule(AppIcons.Refresh, R.string.rating_rules_returns_title, R.string.rating_rules_returns)

        Rule(AppIcons.Clock, R.string.rating_rules_updates_title, R.string.rating_rules_updates)
    }

    AppButton(
        text = stringResource(R.string.rating_rules_close),
        onClick = onDismiss,
        modifier = Modifier.padding(top = 20.dp),
    )
}

@Composable
private fun Rule(icon: ImageVector, @StringRes titleRes: Int, @StringRes textRes: Int) {
    val colors = AppThemeWrapper.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(colors.accentSoft, AppThemeWrapper.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentText,
                modifier = Modifier.size(18.dp),
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(titleRes),
                style = AppThemeWrapper.typography.bodySemibold,
                color = colors.textPrimary,
            )

            Text(
                text = stringResource(textRes),
                style = AppThemeWrapper.typography.subhead,
                color = colors.textSecondary,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun RatingRulesPreview() {
    PreviewSurface {
        Column { Rules(onDismiss = {}) }
    }
}
