package tv.trakt.trakt.ui.snackbar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Alignment.Companion.TopEnd
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W700
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onEmptyClick
import tv.trakt.trakt.common.model.reactions.MediaReactionsSummary
import tv.trakt.trakt.core.reactions.media.MediaReactionsView
import tv.trakt.trakt.core.reactions.media.ui.MediaReactionsBadge
import tv.trakt.trakt.core.share.panel.LocalOpenShare
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.AutoDismissButton
import tv.trakt.trakt.ui.components.buttons.GhostButton
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.VerticalImageAspectRatio
import kotlin.random.Random.Default.nextInt

private val CardShape = RoundedCornerShape(20.dp)
private val PosterShape = RoundedCornerShape(12.dp)
private val PosterHeight = 88.dp
private val ActionHeight = 36.dp

@Composable
internal fun WatchlistAddedCard(
    visuals: WatchlistAddedVisuals,
    onChangeListClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModelKey = remember(visuals) { nextInt().toString() }
    koinViewModel<WatchlistPromptViewModel>(
        key = "prompt-$viewModelKey",
        parameters = { parametersOf(visuals.shareTarget) },
    )

    val openShare = LocalOpenShare.current
    var reactionsActive by remember { mutableStateOf(false) }
    var reactionsCount by remember { mutableIntStateOf(0) }

    WatchlistAddedCardContent(
        title = visuals.shareTarget.title,
        subtitle = visuals.message,
        posterUrl = visuals.posterUrl,
        changeListLabel = visuals.actionLabel,
        timerRunning = !reactionsActive,
        timerKey = reactionsCount,
        onShareClick = {
            onDismiss()
            openShare(visuals.shareTarget)
        },
        onChangeListClick = onChangeListClick,
        onDismiss = onDismiss,
        modifier = modifier,
        reactions = {
            MediaReactionsView(
                viewModel = koinViewModel(
                    key = "reactions-$viewModelKey",
                    parameters = { parametersOf(visuals.reactionsTarget, WATCHLIST_PROMPT_SOURCE) },
                ),
                compact = true,
                onReactionToggle = { reactionsCount++ },
                onActiveChange = { reactionsActive = it },
            )
        },
    )
}

@Composable
private fun WatchlistAddedCardContent(
    title: String,
    subtitle: String,
    posterUrl: String?,
    changeListLabel: String,
    timerRunning: Boolean,
    timerKey: Int,
    modifier: Modifier = Modifier,
    onShareClick: () -> Unit = {},
    onChangeListClick: () -> Unit = {},
    onDismiss: () -> Unit = {},
    reactions: @Composable () -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, CardShape)
            .background(TraktTheme.colors.navigationContainer, CardShape)
            .onEmptyClick()
            .padding(8.dp),
    ) {
        Row(horizontalArrangement = spacedBy(12.dp)) {
            AsyncImage(
                model = posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .height(PosterHeight)
                    .aspectRatio(VerticalImageAspectRatio)
                    .clip(PosterShape)
                    .background(TraktTheme.colors.placeholderContainer),
            )

            Column(
                verticalArrangement = SpaceBetween,
                modifier = Modifier
                    .weight(1F)
                    .height(PosterHeight)
                    .padding(top = 4.dp),
            ) {
                Column(
                    verticalArrangement = spacedBy(2.dp),
                    modifier = Modifier.padding(end = 40.dp),
                ) {
                    Text(
                        text = subtitle,
                        color = TraktTheme.colors.textSecondary,
                        style = TraktTheme.typography.cardSubtitle,
                        maxLines = 1,
                        overflow = Ellipsis,
                    )
                    Text(
                        text = title,
                        color = TraktTheme.colors.textPrimary,
                        style = TraktTheme.typography.cardTitle.copy(fontWeight = W700),
                        maxLines = 1,
                        overflow = Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = CenterVertically,
                    horizontalArrangement = spacedBy(12.dp),
                ) {
                    PrimaryButton(
                        text = stringResource(R.string.button_text_share),
                        textStyle = TraktTheme.typography.buttonTertiary,
                        icon = painterResource(R.drawable.ic_share),
                        iconSize = 16.dp,
                        iconSpace = 6.dp,
                        height = ActionHeight,
                        border = BorderStroke(1.dp, TraktTheme.colors.textSecondary),
                        containerColor = Color.Transparent,
                        contentColor = TraktTheme.colors.textPrimary,
                        onClick = onShareClick,
                    )
                    reactions()
                    Spacer(modifier = Modifier.weight(1F))
                    GhostButton(
                        text = changeListLabel,
                        textStyle = TraktTheme.typography.buttonTertiary,
                        uppercase = false,
                        fillWidth = false,
                        onClick = onChangeListClick,
                    )
                }
            }
        }

        AutoDismissButton(
            running = timerRunning,
            restartKey = timerKey,
            onDismiss = onDismiss,
            modifier = Modifier
                .align(TopEnd)
                .padding(top = 2.dp, end = 4.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        WatchlistAddedCardContent(
            title = "The Lord of the Rings: The Fellowship of the Ring",
            subtitle = stringResource(R.string.action_toast_added_to_watchlist_generic),
            posterUrl = null,
            changeListLabel = stringResource(R.string.action_toast_action_change_list),
            timerRunning = false,
            timerKey = 0,
            modifier = Modifier.padding(16.dp),
            reactions = {
                MediaReactionsBadge(
                    summary = MediaReactionsSummary(),
                    userReactions = persistentListOf(),
                    compact = true,
                )
            },
        )
    }
}
