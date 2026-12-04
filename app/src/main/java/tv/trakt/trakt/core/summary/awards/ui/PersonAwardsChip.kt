package tv.trakt.trakt.core.summary.awards.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.core.summary.awards.AwardsState
import tv.trakt.trakt.core.summary.lore.ui.LoreButton
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun PersonAwardsChip(
    awardsState: AwardsState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badge = awardsState.badge
    AnimatedVisibility(
        visible = awardsState.visible && badge != null,
        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
        modifier = modifier,
    ) {
        if (badge != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(top = 17.dp),
            ) {
                LoreButton(
                    title = awardsBadgeTitle(badge),
                    subtitle = personAwardsBadgeLabel(badge),
                    icon = R.drawable.ic_laurel,
                    iconSize = 16.dp,
                    iconTint = when {
                        badge.wins > 0 -> TraktTheme.colors.awardWinner
                        else -> TraktTheme.colors.textPrimary
                    },
                    onClick = onClick,
                )
            }
        }
    }
}
