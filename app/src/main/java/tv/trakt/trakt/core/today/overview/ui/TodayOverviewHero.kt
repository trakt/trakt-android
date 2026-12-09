package tv.trakt.trakt.core.today.overview.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.home.sections.activity.views.ActivityItemRating
import tv.trakt.trakt.core.today.model.TodayTitleStory
import tv.trakt.trakt.core.today.stories.ui.TodayFaces
import tv.trakt.trakt.core.today.stories.ui.TodayMilestoneChip
import tv.trakt.trakt.core.today.stories.ui.friendActionText
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.PrimaryButton
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

private const val BACKDROP_ALPHA = 0.95F

private val HeroShape = DefaultCardShape
private val BorderWidth = 1.5.dp
private val PlayButtonHeight = 32.dp
private val HeroMinHeight = 190.dp

// Height of the TodayFaces row in the hero header.
private val FacesHeight = 36.dp

@Composable
internal fun TodayOverviewHero(
    story: TodayTitleStory,
    isWatchedToo: Boolean,
    modifier: Modifier = Modifier,
    onPlayClick: () -> Unit = {},
    onMediaClick: (TodayMedia) -> Unit = {},
    onUserClick: (User) -> Unit = {},
) {
    val container = TraktTheme.colors.panelCardContainer
    val latest = story.actions.firstOrNull()
    val onlyUser = story.users.singleOrNull()
    val latestRating = latest?.rating.takeIf { onlyUser != null }

    Box(
        modifier = modifier
            .shadow(TraktTheme.colors.shadowDynamicSmall, HeroShape)
            .clip(HeroShape)
            .background(container)
            .border(BorderWidth, TraktTheme.colors.accent, HeroShape),
    ) {
        AsyncImage(
            model = story.media.images?.getFanartUrl(Images.Size.Medium),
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
                        0F to container.copy(alpha = 0F),
                        0.66F to container.copy(alpha = 0.5F),
                        1F to container,
                    ),
                ),
        )

        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = HeroMinHeight)
                .padding(16.dp)
                .onClick { onMediaClick(story.media) },
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = spacedBy(8.dp),
                    modifier = Modifier
                        .onClick(enabled = onlyUser != null) {
                            onlyUser?.let(onUserClick)
                        },
                ) {
                    TodayFaces(users = story.users)
                    Text(
                        text = onlyUser?.displayName
                            ?: stringResource(R.string.text_today_friends_other, story.users.size),
                        style = TraktTheme.typography.cardTitle.copy(fontSize = 14.sp),
                        color = TraktTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1F, fill = false),
                    )
                }
                story.milestone?.let {
                    TodayMilestoneChip(
                        milestone = it,
                        shadow = TraktTheme.colors.shadowDefault,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = spacedBy(2.dp),
                    modifier = Modifier.weight(1F),
                ) {
                    Text(
                        text = story.media.title,
                        style = TraktTheme.typography.heading5,
                        color = TraktTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = spacedBy(6.dp),
                        modifier = Modifier.heightIn(min = 16.dp),
                    ) {
                        Text(
                            text = when {
                                story.users.size > 1 -> {
                                    stringResource(
                                        R.string.text_today_friends_watched,
                                        story.users.size,
                                    )
                                }
                                latest != null -> {
                                    friendActionText(latest)
                                }
                                else -> {
                                    ""
                                }
                            },
                            style = TraktTheme.typography.cardSubtitle,
                            color = TraktTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1F, fill = false),
                        )
                        latestRating?.let {
                            ActivityItemRating(
                                rating10 = it.toFloat(),
                                starSize = 13.dp,
                            )
                        }
                    }
                    if (isWatchedToo) {
                        TodayWatchedTooTag(
                            full = true,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                PrimaryButton(
                    text = stringResource(R.string.button_text_play_story),
                    icon = painterResource(R.drawable.ic_play),
                    iconSize = 14.dp,
                    iconSpace = 4.dp,
                    height = PlayButtonHeight,
                    textStyle = TraktTheme.typography.buttonTertiary,
                    onClick = onPlayClick,
                    modifier = Modifier
                        .shadow(TraktTheme.colors.shadowDefault, CircleShape),
                )
            }
        }
    }
}

@Composable
internal fun TodayOverviewHeroSkeleton(modifier: Modifier = Modifier) {
    val color by rememberInfiniteTransition(label = "todayHeroShimmer")
        .animateColor(
            initialValue = TraktTheme.colors.skeletonContainer,
            targetValue = TraktTheme.colors.skeletonShimmer,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "todayHeroShimmerColor",
        )

    Box(
        modifier = modifier
            .heightIn(min = HeroMinHeight)
            .background(color, HeroShape),
    ) {
        Column(
            verticalArrangement = spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Spacer(Modifier.height(FacesHeight))
            Column(verticalArrangement = spacedBy(4.dp)) {
                Text(text = "", style = TraktTheme.typography.heading5)
                Text(text = "", style = TraktTheme.typography.cardSubtitle)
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

@PreviewTraktLightDark
@Composable
private fun NoMilestonePreview() {
    TraktThemePreview {
        TodayOverviewHero(
            story = PreviewTodayStory.copy(
                actions = persistentListOf(PreviewTodayAction.copy(watchRating = null)),
                milestone = null,
            ),
            isWatchedToo = false,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun SkeletonPreview() {
    TraktThemePreview {
        TodayOverviewHeroSkeleton(modifier = Modifier.fillMaxWidth())
    }
}
