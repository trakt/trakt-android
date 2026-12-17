package tv.trakt.trakt.wear.core.checkin.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import tv.trakt.trakt.common.model.reactions.MediaReaction
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.wear.ui.theme.TraktTheme

private const val REACTIONS_PER_ROW = 3
private const val DISABLED_ALPHA = 0.3F

// Three in a row must fit the width of a small round screen away from its centre line.
private val reactionSize = 45.dp
private val reactionSpacing = 6.dp

private val reactionRows = MediaReaction.entries.chunked(REACTIONS_PER_ROW)

/**
 * Every reaction for the checked-in title. Up to [MediaReaction.MAX_PER_MEDIA] can be picked, and
 * the rest dims once the cap is reached. While [pending] waits for the phone, every other
 * reaction is disabled.
 */
@Composable
internal fun CheckInReactionsView(
    reactions: List<MediaReaction>,
    modifier: Modifier = Modifier,
    pending: MediaReaction? = null,
    onReactionClick: (MediaReaction) -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val listState = rememberScalingLazyListState()
    val isFull = reactions.size >= MediaReaction.MAX_PER_MEDIA

    ScreenScaffold(
        scrollState = listState,
        modifier = modifier.background(TraktTheme.colors.backgroundPrimary),
    ) { contentPadding ->
        ScalingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                ListHeader {
                    Text(
                        text = stringResource(R.string.header_media_reactions),
                        color = TraktTheme.colors.textPrimary,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
            items(reactionRows) { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(reactionSpacing),
                ) {
                    row.forEach { reaction ->
                        val selected = reaction in reactions
                        ReactionItem(
                            reaction = reaction,
                            selected = selected,
                            pending = reaction == pending,
                            enabled = pending == null && (selected || !isFull),
                            onClick = {
                                haptic.performHapticFeedback(
                                    if (selected) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
                                )
                                onReactionClick(reaction)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReactionItem(
    reaction: MediaReaction,
    selected: Boolean,
    pending: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(reactionSize)
            .alpha(if (enabled || pending) 1F else DISABLED_ALPHA)
            .clip(CircleShape)
            .background(
                when {
                    selected -> TraktTheme.colors.reactionsSummaryContainer
                    else -> Color.Transparent
                },
            )
            .toggleable(
                value = selected,
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onClick() },
            ),
    ) {
        Text(
            text = reaction.emoji,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun Preview() {
    TraktTheme {
        CheckInReactionsView(
            reactions = listOf(MediaReaction.HeartEyes, MediaReaction.Rofl),
        )
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun PreviewFull() {
    TraktTheme {
        CheckInReactionsView(
            reactions = listOf(MediaReaction.HeartEyes, MediaReaction.Love, MediaReaction.Rofl),
        )
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun PreviewPending() {
    TraktTheme {
        CheckInReactionsView(
            reactions = listOf(MediaReaction.HeartEyes, MediaReaction.Love),
            pending = MediaReaction.Love,
        )
    }
}
