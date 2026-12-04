@file:OptIn(ExperimentalLayoutApi::class)

package tv.trakt.trakt.core.summary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.core.summary.awards.AwardsState
import tv.trakt.trakt.core.summary.awards.ui.awardsBadgeLabel
import tv.trakt.trakt.core.summary.awards.ui.awardsBadgeTitle
import tv.trakt.trakt.core.summary.lore.MediaLoreState
import tv.trakt.trakt.core.summary.lore.ui.LoreButton
import tv.trakt.trakt.core.summary.lore.ui.earlierTitlesLabel
import tv.trakt.trakt.core.summary.recap.SeasonRecapState
import tv.trakt.trakt.core.summary.recap.ui.recapScopeLabel
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun MediaDetailsButtonsView(
    awardsState: AwardsState,
    loreState: MediaLoreState,
    recapState: SeasonRecapState,
    onAwardsClick: () -> Unit,
    onLoreClick: () -> Unit,
    onRecapClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = awardsState.visible || loreState.visible || recapState.visible,
        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
        modifier = modifier,
    ) {
        FlowRow(
            horizontalArrangement = spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = spacedBy(8.dp, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 17.dp),
        ) {
            val badge = awardsState.badge
            if (awardsState.visible && badge != null) {
                LoreButton(
                    title = awardsBadgeTitle(badge),
                    subtitle = awardsBadgeLabel(badge),
                    icon = R.drawable.ic_laurel,
                    iconSize = 16.dp,
                    iconTint = when {
                        badge.wins > 0 -> TraktTheme.colors.awardWinner
                        else -> TraktTheme.colors.textPrimary
                    },
                    onClick = onAwardsClick,
                    modifier = Modifier.fillMaxRowHeight(),
                )
            }

            if (loreState.visible) {
                LoreButton(
                    subtitle = loreState.lore?.let { earlierTitlesLabel(it) },
                    onClick = onLoreClick,
                    modifier = Modifier.fillMaxRowHeight(),
                )
            }

            val caughtUp = recapState.caughtUp
            if (recapState.visible && caughtUp != null) {
                LoreButton(
                    title = stringResource(R.string.button_text_catch_up),
                    subtitle = recapScopeLabel(caughtUp),
                    icon = R.drawable.ic_replay,
                    onClick = onRecapClick,
                    modifier = Modifier.fillMaxRowHeight(),
                )
            }
        }
    }
}
