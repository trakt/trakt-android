@file:OptIn(ExperimentalCoilApi::class)

package tv.trakt.trakt.ui.snackbar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Alignment.Companion.TopEnd
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W500
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import kotlinx.collections.immutable.toImmutableList
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onEmptyClick
import tv.trakt.trakt.common.model.reactions.MediaReaction
import tv.trakt.trakt.common.model.reactions.MediaReactionsSummary
import tv.trakt.trakt.core.reactions.media.MediaReactionsView
import tv.trakt.trakt.core.reactions.media.ui.MediaReactionsBadge
import tv.trakt.trakt.core.share.panel.LocalOpenShare
import tv.trakt.trakt.core.share.panel.ShareIconButton
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.AutoDismissButton
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.VerticalImageAspectRatio
import kotlin.random.Random.Default.nextInt

private val CardShape = RoundedCornerShape(20.dp)
private val PosterShape = RoundedCornerShape(14.dp)
private val CardPadding = 7.dp
private val PosterHeight = 76.dp
private val PosterShadow = 3.dp
private val ActionHeight = 30.dp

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
            .dropShadow(
                shape = CardShape,
                shadow = remember {
                    Shadow(
                        radius = 1.dp,
                        color = Color.Black,
                        spread = 0.75.dp,
                        alpha = 0.1F,
                    )
                },
            )
            .background(TraktTheme.colors.navigationContainer, CardShape)
            .onEmptyClick()
            .padding(CardPadding),
    ) {
        Row(horizontalArrangement = spacedBy(10.dp)) {
            AsyncImage(
                model = posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .height(PosterHeight)
                    .aspectRatio(VerticalImageAspectRatio)
                    .shadow(PosterShadow, PosterShape)
                    .clip(PosterShape)
                    .background(TraktTheme.colors.placeholderContainer),
            )

            Column(
                verticalArrangement = SpaceBetween,
                modifier = Modifier
                    .weight(1F)
                    .height(PosterHeight)
                    .padding(vertical = 2.dp),
            ) {
                Column(
                    verticalArrangement = spacedBy(2.dp),
                    modifier = Modifier.padding(end = 42.dp),
                ) {
                    Text(
                        text = title,
                        color = TraktTheme.colors.textPrimary,
                        style = TraktTheme.typography.cardTitle.copy(fontWeight = W500),
                        maxLines = 1,
                        overflow = Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        color = TraktTheme.colors.textSecondary,
                        style = TraktTheme.typography.cardSubtitle.copy(fontSize = 11.sp),
                        maxLines = 1,
                        overflow = Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = CenterVertically,
                    horizontalArrangement = spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 5.dp),
                ) {
                    PrimaryButton(
                        text = changeListLabel,
                        textStyle = TraktTheme.typography.buttonTertiary,
                        height = ActionHeight,
                        border = BorderStroke(1.dp, TraktTheme.colors.chipContainer),
                        containerColor = Color.Transparent,
                        contentColor = TraktTheme.colors.textPrimary,
                        onClick = onChangeListClick,
                    )
                    Box(modifier = Modifier.weight(1F)) {
                        reactions()
                    }
                    ShareIconButton(
                        size = 21.dp,
                        onClick = onShareClick,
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

@Composable
private fun PreviewContainer(content: @Composable () -> Unit) {
    TraktThemePreview {
        val previewHandler = AsyncImagePreviewHandler {
            ColorImage(Color.Blue.toArgb())
        }
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
            content()
        }
    }
}

@Composable
private fun PreviewReactions(reactions: List<MediaReaction> = emptyList()) {
    MediaReactionsBadge(
        summary = MediaReactionsSummary(),
        userReactions = reactions.toImmutableList(),
        compact = true,
    )
}

@PreviewTraktLightDark
@Composable
private fun PosterPreview() {
    PreviewContainer {
        WatchlistAddedCardContent(
            title = "Dune: Part Two",
            subtitle = stringResource(R.string.action_toast_added_to_watchlist_generic),
            posterUrl = "",
            changeListLabel = stringResource(R.string.action_toast_action_change_list),
            timerRunning = false,
            timerKey = 0,
            modifier = Modifier.padding(16.dp),
            reactions = { PreviewReactions() },
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun ReactedPreview() {
    PreviewContainer {
        WatchlistAddedCardContent(
            title = "Severance",
            subtitle = stringResource(R.string.action_toast_added_to_watchlist_generic),
            posterUrl = "",
            changeListLabel = stringResource(R.string.action_toast_action_change_list),
            timerRunning = true,
            timerKey = 0,
            modifier = Modifier.padding(16.dp),
            reactions = { PreviewReactions(listOf(MediaReaction.Fire)) },
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PlaceholderPreview() {
    PreviewContainer {
        WatchlistAddedCardContent(
            title = "The Lord of the Rings: The Fellowship of the Ring",
            subtitle = stringResource(R.string.action_toast_added_to_watchlist_generic),
            posterUrl = null,
            changeListLabel = stringResource(R.string.action_toast_action_change_list),
            timerRunning = false,
            timerKey = 0,
            modifier = Modifier.padding(16.dp),
            reactions = { PreviewReactions() },
        )
    }
}
