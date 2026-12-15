package tv.trakt.trakt.core.summary.ui.header

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.core.translations.model.MediaTranslation
import tv.trakt.trakt.common.helpers.coil.withFallback
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.capitalize
import tv.trakt.trakt.common.helpers.extensions.mediumDateTimeFormat
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.toLocal
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.ExternalRating
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.core.summary.ui.header.components.DetailsHeaderCreators
import tv.trakt.trakt.core.summary.ui.header.components.DetailsHeaderDate
import tv.trakt.trakt.core.summary.ui.header.components.DetailsHeaderMeta
import tv.trakt.trakt.core.summary.ui.header.components.DetailsHeaderRatings
import tv.trakt.trakt.core.summary.ui.header.components.toCreators
import tv.trakt.trakt.core.summary.ui.header.poster.DetailsHeaderPosterHorizontal
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.theme.TraktTheme

private val SwipeThreshold = 48.dp
private val EpisodeArrowIconSize = 18.dp
private val EpisodeArrowTouchWidth = 72.dp
private val EpisodeArrowTouchHeight = 32.dp
private val EpisodeArrowIconInset = (EpisodeArrowTouchHeight - EpisodeArrowIconSize) / 2
private val SwipeRevealDistance = EpisodeArrowIconSize + 8.dp
private val SwipeMaxTravel = SwipeRevealDistance + 20.dp
private val SwipeChevronShift = 8.dp
private val SwipeHintOffset = 24.dp
private const val SWIPE_BLOCKED_TRAVEL = 0.3F
private const val SWIPE_RESISTANCE_BLOCKED = 0.1F
private const val SWIPE_HINT_DELAY_MS = 500L
private const val SWIPE_HINT_DURATION_MS = 1500

@Composable
internal fun EpisodeDetailsTitleBar(
    episode: Episode,
    show: Show,
    episodeTranslation: MediaTranslation?,
    spoilersHidden: Boolean,
    onShowClick: (Show) -> Unit,
    onShareClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val episodeTitle = (episodeTranslation?.title ?: episode.title).takeUnless { spoilersHidden }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back_arrow),
            tint = TraktTheme.colors.textPrimary,
            contentDescription = null,
            modifier = Modifier
                .size(24.dp)
                .onClick(onClick = onBackClick),
        )

        TraktHeader(
            title = show.title,
            titleTrailing = {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    tint = TraktTheme.colors.textPrimary,
                    contentDescription = null,
                    modifier = Modifier
                        .size(12.dp)
                        .graphicsLayer {
                            translationX = -2.dp.toPx()
                            translationY = 0.5.dp.toPx()
                        },
                )
            },
            subtitle = listOfNotNull(
                stringResource(R.string.episode_footer_season_episode, episode.season, episode.number),
                episodeTitle?.takeIf { it.isNotBlank() },
            ).joinToString(" - "),
            modifier = Modifier
                .weight(1F)
                .onClick(onClick = { onShowClick(show) }),
        )

        Icon(
            painter = painterResource(R.drawable.ic_share),
            tint = TraktTheme.colors.textPrimary,
            contentDescription = null,
            modifier = Modifier
                .size(22.dp)
                .onClick(onClick = onShareClick),
        )
    }
}

@Composable
internal fun EpisodeDetailsHeader(
    episode: Episode,
    show: Show,
    ratings: ExternalRating?,
    creator: Person?,
    playsCount: Int?,
    spoilersHidden: Boolean,
    loading: Boolean,
    onCreatorClick: (Person) -> Unit,
    onWatchedClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPreviousClick: (() -> Unit)? = null,
    onNextClick: (() -> Unit)? = null,
    swipeHint: Boolean = false,
    onSwipeHintShown: () -> Unit = {},
) {
    val isReleased = episode.rememberReleased()

    DetailsHeader(
        poster = {
            EpisodeSwipeBox(
                onPreviousClick = onPreviousClick,
                onNextClick = onNextClick,
                swipeHint = swipeHint,
                onSwipeHintShown = onSwipeHintShown,
            ) {
                DetailsHeaderPosterHorizontal(
                    imageUrl = when {
                        spoilersHidden -> {
                            show.images?.getFanartUrl()
                        }
                        else -> {
                            episode.images?.getScreenshotUrl()
                                .withFallback(show.images?.getFanartUrl())
                        }
                    },
                    accentColor = null,
                    loading = loading,
                    creditsCount = 0,
                    playsCount = playsCount,
                    watched = (playsCount ?: 0) > 0,
                    watching = false,
                    topBarVisible = false,
                    onBackClick = {},
                    onShareClick = {},
                    onWatchedClick = onWatchedClick,
                    modifier = Modifier.padding(
                        horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
                    ),
                )
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(12.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth(),
            ) {
                EpisodeArrow(
                    onClick = onPreviousClick,
                    modifier = Modifier.graphicsLayer { rotationZ = 180F },
                )
                EpisodeNumberTitle(
                    title = stringResource(
                        R.string.text_season_episode_number,
                        episode.season,
                        episode.number,
                    ).replace("•", " · "),
                    modifier = Modifier.weight(1F, fill = false),
                )
                EpisodeArrow(
                    onClick = onNextClick,
                )
            }
            DetailsHeaderCreators(
                label = stringResource(R.string.text_directed_by_short),
                creators = creator.toCreators(),
                onCreatorClick = onCreatorClick,
            )
        },
        details = {
            val genres = remember { show.genres.take(1).toImmutableList() }
            DetailsHeaderMeta(
                genres = genres,
                date = {
                    DetailsHeaderDate(
                        text = episode.releasedAt?.toLocal()
                            ?.format(mediumDateTimeFormat())
                            ?.capitalize()
                            ?: show.year.toString(),
                        isReleased = isReleased,
                    )
                },
                runtime = episode.runtime,
                certification = show.certification,
            )
        },
        ratings = {
            DetailsHeaderRatings(
                traktRatings = episode.rating.ratingPercent.takeIf { isReleased },
                externalRatings = ratings,
                imdbId = episode.ids.imdb ?: show.ids.imdb,
                rottenVisible = false,
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun EpisodeSwipeBox(
    onPreviousClick: (() -> Unit)?,
    onNextClick: (() -> Unit)?,
    swipeHint: Boolean,
    onSwipeHintShown: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThreshold = with(density) { SwipeThreshold.toPx() }
    val revealDistance = with(density) { SwipeRevealDistance.toPx() }
    val maxSwipeTravel = with(density) { SwipeMaxTravel.toPx() }
    val currentPrevious by rememberUpdatedState(onPreviousClick)
    val currentNext by rememberUpdatedState(onNextClick)
    val offset = remember { Animatable(0F) }
    val hasAdjacent = onPreviousClick != null || onNextClick != null

    LaunchedEffect(swipeHint, hasAdjacent) {
        if (!swipeHint || !hasAdjacent) return@LaunchedEffect

        delay(SWIPE_HINT_DELAY_MS)
        if (offset.value != 0F) return@LaunchedEffect

        val hint = with(density) { SwipeHintOffset.toPx() }
        val first = if (currentNext != null) -hint else hint
        val bothSides = currentPrevious != null && currentNext != null
        try {
            offset.animateTo(
                targetValue = 0F,
                animationSpec = keyframes {
                    durationMillis = SWIPE_HINT_DURATION_MS
                    first at 220
                    if (bothSides) -first * 0.8F at 520
                    first * 0.3F at 780
                },
            )
        } finally {
            onSwipeHintShown()
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                var dragAmount = 0F
                detectHorizontalDragGestures(
                    onDragStart = { dragAmount = 0F },
                    onDragEnd = {
                        val action = when {
                            dragAmount > swipeThreshold -> currentPrevious
                            dragAmount < -swipeThreshold -> currentNext
                            else -> null
                        }
                        action?.invoke()
                        scope.launch { offset.animateTo(0F, spring()) }
                    },
                    onDragCancel = {
                        scope.launch { offset.animateTo(0F, spring()) }
                    },
                    onHorizontalDrag = { change, delta ->
                        change.consume()
                        dragAmount += delta
                        val target = when {
                            dragAmount > 0 && currentPrevious != null -> currentPrevious
                            dragAmount < 0 && currentNext != null -> currentNext
                            else -> null
                        }
                        val resistance = when {
                            target != null -> revealDistance / swipeThreshold
                            else -> SWIPE_RESISTANCE_BLOCKED
                        }
                        val maxTravel = when {
                            target != null -> maxSwipeTravel
                            else -> revealDistance * SWIPE_BLOCKED_TRAVEL
                        }
                        scope.launch {
                            offset.snapTo((dragAmount * resistance).coerceIn(-maxTravel, maxTravel))
                        }
                    },
                )
            },
    ) {
        SwipeChevron(
            visible = onPreviousClick != null,
            pointsLeft = true,
            progress = { (offset.value / revealDistance).coerceIn(0F, 1F) },
            modifier = Modifier.align(Alignment.CenterStart),
        )

        SwipeChevron(
            visible = onNextClick != null,
            pointsLeft = false,
            progress = { (-offset.value / revealDistance).coerceIn(0F, 1F) },
            modifier = Modifier.align(Alignment.CenterEnd),
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = offset.value },
        ) {
            content()
        }
    }
}

@Composable
private fun SwipeChevron(
    visible: Boolean,
    pointsLeft: Boolean,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    if (visible) {
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            tint = TraktTheme.colors.textPrimary,
            contentDescription = null,
            modifier = modifier
                .padding(horizontal = TraktTheme.spacing.mainPageHorizontalSpace)
                .size(EpisodeArrowIconSize)
                .graphicsLayer {
                    val value = progress()
                    val outward = if (pointsLeft) -1F else 1F
                    rotationZ = if (pointsLeft) 180F else 0F
                    translationX = outward * (1F - value) * SwipeChevronShift.toPx()
                    alpha = value
                    scaleX = 0.6F + (0.4F * value)
                    scaleY = 0.6F + (0.4F * value)
                },
        )
    }
}

@Composable
private fun EpisodeNumberTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    val titleStyle = TraktTheme.typography.heading3.copy(fontSize = 22.sp)

    Text(
        text = title,
        textAlign = TextAlign.Center,
        color = TraktTheme.colors.textPrimary,
        style = titleStyle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(
            maxFontSize = titleStyle.fontSize,
            minFontSize = 16.sp,
            stepSize = 2.sp,
        ),
        modifier = modifier,
    )
}

@Composable
private fun EpisodeArrow(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .size(width = EpisodeArrowTouchWidth, height = EpisodeArrowTouchHeight)
            .alpha(if (onClick != null) 1F else 0F)
            .onClick(enabled = onClick != null, onClick = { onClick?.invoke() }),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            tint = TraktTheme.colors.textPrimary,
            contentDescription = null,
            modifier = Modifier
                .padding(start = EpisodeArrowIconInset)
                .size(EpisodeArrowIconSize),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewTitleBar() {
    TraktThemePreview {
        Column(verticalArrangement = spacedBy(16.dp)) {
            EpisodeDetailsTitleBar(
                episode = PreviewData.episode1,
                show = PreviewData.show1,
                episodeTranslation = null,
                spoilersHidden = false,
                onShowClick = {},
                onShareClick = {},
                onBackClick = {},
            )
            EpisodeDetailsTitleBar(
                episode = PreviewData.episode1,
                show = PreviewData.show1,
                episodeTranslation = null,
                spoilersHidden = true,
                onShowClick = {},
                onShareClick = {},
                onBackClick = {},
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewHeader() {
    TraktThemePreview {
        EpisodeDetailsHeader(
            episode = PreviewData.episode1,
            show = PreviewData.show1,
            ratings = null,
            creator = PreviewData.person1,
            playsCount = 1,
            spoilersHidden = false,
            loading = false,
            onCreatorClick = {},
            onWatchedClick = {},
            onPreviousClick = {},
            onNextClick = {},
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewHeaderFirstEpisodeLoading() {
    TraktThemePreview {
        EpisodeDetailsHeader(
            episode = PreviewData.episode1,
            show = PreviewData.show1,
            ratings = null,
            creator = null,
            playsCount = null,
            spoilersHidden = true,
            loading = true,
            onCreatorClick = {},
            onWatchedClick = {},
            onNextClick = {},
        )
    }
}
