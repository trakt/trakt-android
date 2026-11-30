package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.core.today.model.TodayTitleStory
import tv.trakt.trakt.core.today.stories.ui.TodayFaces
import tv.trakt.trakt.core.today.stories.ui.TodayMilestoneChip
import tv.trakt.trakt.core.today.stories.ui.friendActionText
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.theme.TraktTheme

private const val POSTER_RATIO = 2F / 3F
private const val BACKDROP_ALPHA = 0.5F

private val HeroShape = RoundedCornerShape(16.dp)
private val PosterShape = RoundedCornerShape(12.dp)
private val PosterWidth = 104.dp
private val PlayButtonHeight = 36.dp

@Composable
internal fun TodayOverviewHero(
    story: TodayTitleStory,
    isWatchedToo: Boolean,
    modifier: Modifier = Modifier,
    onPlayClick: () -> Unit = {},
    onMediaClick: (TodayMedia) -> Unit = {},
) {
    val container = TraktTheme.colors.panelCardContainer
    val latest = story.actions.firstOrNull()
    val onlyUser = story.users.singleOrNull()

    Box(
        modifier = modifier
            .clip(HeroShape)
            .background(container),
    ) {
        AsyncImage(
            model = story.media.images?.getFanartUrl(Images.Size.MEDIUM),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(BACKDROP_ALPHA),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0F to container.copy(alpha = 0.2F),
                        1F to container,
                    ),
                ),
        )

        Column(
            verticalArrangement = spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(8.dp),
            ) {
                TodayFaces(users = story.users)
                Text(
                    text = onlyUser?.displayName
                        ?: stringResource(R.string.text_today_friends_other, story.users.size),
                    style = TraktTheme.typography.cardTitle,
                    color = TraktTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1F, fill = false),
                )
                story.milestone?.let {
                    TodayMilestoneChip(milestone = it)
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = spacedBy(16.dp),
            ) {
                AsyncImage(
                    model = story.media.images?.getPosterUrl(Images.Size.MEDIUM),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(PosterWidth)
                        .aspectRatio(POSTER_RATIO)
                        .clip(PosterShape)
                        .background(TraktTheme.colors.placeholderContainer)
                        .onClick { onMediaClick(story.media) },
                )

                Column(
                    verticalArrangement = spacedBy(4.dp),
                    modifier = Modifier.weight(1F),
                ) {
                    Text(
                        text = story.media.title,
                        style = TraktTheme.typography.heading5,
                        color = TraktTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            story.users.size > 1 -> stringResource(
                                R.string.text_today_friends_watched,
                                story.users.size,
                            )
                            latest != null -> friendActionText(latest)
                            else -> ""
                        },
                        style = TraktTheme.typography.cardSubtitle,
                        color = TraktTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isWatchedToo) {
                        TodayWatchedTooTag(full = true)
                    }
                    PrimaryButton(
                        text = stringResource(R.string.button_text_play_story),
                        icon = painterResource(R.drawable.ic_play),
                        iconSize = 14.dp,
                        height = PlayButtonHeight,
                        textStyle = TraktTheme.typography.buttonTertiary,
                        onClick = onPlayClick,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        TodayOverviewHero(
            story = PreviewTodayStory,
            isWatchedToo = true,
        )
    }
}
