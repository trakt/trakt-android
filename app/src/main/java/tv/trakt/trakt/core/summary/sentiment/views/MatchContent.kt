package tv.trakt.trakt.core.summary.sentiment.views

import android.icu.text.ListFormatter
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W700
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.mediumDateFormat
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.rememberPercentFormat
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.MediaMatch
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.recommended.RecommendedSource
import tv.trakt.trakt.core.summary.ui.views.insights.LOVED_ON_TRAKT_FROM
import tv.trakt.trakt.core.summary.ui.views.insights.MatchRing
import tv.trakt.trakt.core.summary.ui.views.insights.MatchRingSize
import tv.trakt.trakt.core.summary.ui.views.insights.MatchTier
import tv.trakt.trakt.core.summary.ui.views.insights.MatchTierHeading
import tv.trakt.trakt.core.summary.ui.views.insights.MatchTierHeadingSize
import tv.trakt.trakt.core.summary.ui.views.insights.MatchTierLadder
import tv.trakt.trakt.core.summary.ui.views.insights.color
import tv.trakt.trakt.core.summary.ui.views.insights.isLikedOnTrakt
import tv.trakt.trakt.core.summary.ui.views.insights.matchHeadline
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

private const val MAX_POSTERS = 4
private const val STORY_DETAIL_LINES = 2
private const val CROSSFADE_DURATION_MS = 250

private val SectionGap = 24.dp
private val ProfileGap = 16.dp
private val StoriesGap = 12.dp
private val StoriesTitleGap = 12.dp
private val StoryContentGap = 12.dp
private val StoryTextGap = 2.dp
private val StoryCorner = 20.dp
private val StoryPadding = 14.dp
private val StoryArtHeight = 52.dp
private val BadgeSize = 44.dp
private val BadgeCorner = 100.dp
private val BadgePadding = 12.dp
private val PosterWidth = 36.dp
private val PosterOverlap = (-12).dp
private val PosterCorner = 8.dp
private val PosterBorder = 2.dp

internal data class MatchMedia(
    val ratingPercent: Int?,
    val votes: Int,
    val release: LocalDate?,
)

@Composable
internal fun MatchContent(
    match: MediaMatch,
    media: MatchMedia,
    avatarUrl: String?,
    reasons: ImmutableList<RecommendedSource>,
    reasonsLoading: LoadingState,
    vip: Boolean,
    modifier: Modifier = Modifier,
    onMovieClick: (TraktId) -> Unit = {},
    onShowClick: (TraktId) -> Unit = {},
    upsell: @Composable () -> Unit = {},
) {
    val storyColor = MatchTier.of(match.score, match.kind)?.color(match.kind)
        ?: TraktTheme.colors.textSecondary

    Column(
        verticalArrangement = spacedBy(SectionGap),
        modifier = modifier.fillMaxWidth(),
    ) {
        MatchProfile(
            match = match,
            headline = matchHeadline(
                match = match,
                ratingPercent = media.ratingPercent,
                votes = media.votes,
            ),
            avatarUrl = avatarUrl,
        )

        when (match.kind) {
            MediaMatch.Kind.Hype -> {
                HypeStories(
                    match = match,
                    release = media.release,
                    storyColor = storyColor,
                    onMovieClick = onMovieClick,
                )
            }
            MediaMatch.Kind.Match -> {
                MatchStories(
                    match = match,
                    media = media,
                    sources = reasons.take(MAX_POSTERS),
                    sourcesLoading = vip && !match.isLow && reasonsLoading != LoadingState.Done,
                    storyColor = storyColor,
                    onMovieClick = onMovieClick,
                    onShowClick = onShowClick,
                )
            }
        }

        if (!vip) {
            upsell()
        }
    }
}

internal enum class MatchProfileSize(
    val ring: MatchRingSize,
    val heading: MatchTierHeadingSize,
    val gap: Dp,
) {
    Small(MatchRingSize.Card, MatchTierHeadingSize.Small, 8.dp),
    Drawer(MatchRingSize.Drawer, MatchTierHeadingSize.Drawer, ProfileGap),
}

@Composable
internal fun MatchProfile(
    match: MediaMatch,
    headline: String?,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: MatchProfileSize = MatchProfileSize.Drawer,
) {
    Column(
        verticalArrangement = spacedBy(ProfileGap),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = spacedBy(size.gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MatchRing(
                score = match.score,
                kind = match.kind,
                avatarUrl = avatarUrl,
                size = size.ring,
            )
            MatchTierHeading(
                score = match.score,
                kind = match.kind,
                headline = headline,
                size = size.heading,
                modifier = Modifier.weight(1F),
            )
        }
        if (size == MatchProfileSize.Drawer) {
            MatchTierLadder(
                score = match.score,
                kind = match.kind,
            )
        }
    }
}

@Composable
private fun MatchStories(
    match: MediaMatch,
    media: MatchMedia,
    sources: List<RecommendedSource>,
    sourcesLoading: Boolean,
    storyColor: Color,
    onMovieClick: (TraktId) -> Unit,
    onShowClick: (TraktId) -> Unit,
) {
    val ratingPercent = media.ratingPercent?.takeIf { isLikedOnTrakt(it, media.votes) }
    val hasStories = sourcesLoading || sources.isNotEmpty() || match.taste.isNotEmpty() || ratingPercent != null

    if (hasStories) {
        StoriesColumn(title = stringResource(R.string.header_match_why)) {
            if (sourcesLoading) {
                InsightsStorySkeleton()
            } else if (sources.isNotEmpty()) {
                val posterUrls = remember(sources) {
                    sources.map { it.movie?.images?.getPosterUrl() ?: it.show?.images?.getPosterUrl() }
                }
                val inspection = LocalInspectionMode.current
                var settledPosters by remember(sources) { mutableIntStateOf(0) }
                val postersReady = inspection || settledPosters >= posterUrls.count { it != null }
                val contentAlpha by animateFloatAsState(
                    targetValue = if (postersReady) 1F else 0F,
                    animationSpec = tween(CROSSFADE_DURATION_MS),
                    label = "storyCrossfade",
                )

                Box {
                    InsightsStory(
                        title = stringResource(R.string.text_match_because_liked),
                        detail = rememberListFormat(sources.mapNotNull { it.movie?.title ?: it.show?.title }),
                        modifier = Modifier.alpha(contentAlpha),
                    ) {
                        sources.forEachIndexed { index, source ->
                            val movie = source.movie
                            val show = source.show
                            StoryPoster(
                                url = posterUrls[index],
                                onSettled = { settledPosters++ },
                                onClick = {
                                    when {
                                        movie != null -> onMovieClick(movie.ids.trakt)
                                        show != null -> onShowClick(show.ids.trakt)
                                    }
                                },
                            )
                        }
                    }

                    if (contentAlpha < 1F) {
                        InsightsStorySkeleton(
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(1F - contentAlpha),
                        )
                    }
                }
            }

            TasteStory(taste = match.taste, storyColor = storyColor)

            if (ratingPercent != null) {
                InsightsStory(
                    title = stringResource(
                        if (ratingPercent >= LOVED_ON_TRAKT_FROM) {
                            R.string.text_match_rating_loved
                        } else {
                            R.string.text_match_rating_liked
                        },
                    ),
                    detail = stringResource(
                        R.string.text_match_rating_votes,
                        rememberNumberFormat(media.votes),
                    ),
                ) {
                    StoryBadge(text = ratingPercent.rememberPercentFormat(), color = storyColor)
                }
            }
        }
    }
}

@Composable
private fun HypeStories(
    match: MediaMatch,
    release: LocalDate?,
    storyColor: Color,
    onMovieClick: (TraktId) -> Unit,
) {
    val series = match.reasons?.series
    val listsTop = match.reasons?.listsTop

    Column(verticalArrangement = spacedBy(StoriesGap)) {
        if (series != null || listsTop != null || match.taste.isNotEmpty()) {
            StoriesColumn(title = stringResource(R.string.header_hype_why)) {
                if (series != null) {
                    InsightsStory(
                        title = stringResource(R.string.text_hype_series_rated),
                        detail = stringResource(
                            when (series.usual) {
                                MediaMatch.Usual.Above -> R.string.text_hype_series_above
                                MediaMatch.Usual.Below -> R.string.text_hype_series_below
                                MediaMatch.Usual.About -> R.string.text_hype_series_about
                            },
                        ),
                    ) {
                        series.films.takeLast(MAX_POSTERS).forEach { film ->
                            StoryPoster(
                                url = Images.forMovie(film.id).getPosterUrl(),
                                onClick = { onMovieClick(film.id) },
                            )
                        }
                    }
                }

                if (listsTop != null) {
                    InsightsStory(
                        title = stringResource(R.string.text_hype_lists),
                        detail = stringResource(R.string.text_hype_lists_detail),
                    ) {
                        StoryBadge(
                            text = stringResource(R.string.text_hype_lists_badge, listsTop.toString()),
                            color = storyColor,
                        )
                    }
                }

                TasteStory(taste = match.taste, storyColor = storyColor)
            }
        }

        if (release != null) {
            Text(
                text = stringResource(
                    R.string.text_hype_out_on,
                    mediumDateFormat().format(release),
                ),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller,
            )
        }
    }
}

@Composable
private fun TasteStory(
    taste: ImmutableList<MediaMatch.Taste>,
    storyColor: Color,
) {
    if (taste.isNotEmpty()) {
        InsightsStory(
            title = stringResource(R.string.text_insights_taste),
            detail = taste.joinToString(" • ") { it.label },
        ) {
            StoryBadge(text = "♥", color = storyColor)
        }
    }
}

@Composable
private fun StoriesColumn(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = spacedBy(StoriesTitleGap)) {
        Text(
            text = title,
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.paragraph.copy(fontWeight = W700),
        )
        content()
    }
}

@Composable
private fun InsightsStory(
    title: String,
    detail: String,
    modifier: Modifier = Modifier,
    art: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(StoryCorner)
    Row(
        horizontalArrangement = spacedBy(StoryContentGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .shadow(TraktTheme.colors.shadowDynamicSmall, shape)
            .background(storyBackground(), shape)
            .padding(StoryPadding),
    ) {
        Row(
            horizontalArrangement = spacedBy(PosterOverlap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(StoryArtHeight)
                .defaultMinSize(minWidth = BadgeSize),
            content = art,
        )
        Column(verticalArrangement = spacedBy(StoryTextGap, Alignment.CenterVertically)) {
            Text(
                text = title,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W700),
            )
            Text(
                text = detail,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller,
                maxLines = STORY_DETAIL_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InsightsStorySkeleton(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        InsightsStory(
            title = "",
            detail = "",
            modifier = Modifier.alpha(0F),
            art = {},
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(StoryCorner))
                .background(TraktTheme.colors.skeletonContainer),
        )
    }
}

@Composable
private fun StoryBadge(
    text: String,
    color: Color,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(BadgeSize)
            .defaultMinSize(minWidth = BadgeSize)
            .clip(RoundedCornerShape(BadgeCorner))
            .background(color.copy(alpha = 0.16F))
            .padding(horizontal = BadgePadding),
    ) {
        Text(
            text = text,
            color = color,
            style = TraktTheme.typography.meta.copy(fontSize = 12.sp, fontWeight = W700),
            maxLines = 1,
        )
    }
}

@Composable
private fun StoryPoster(
    url: String?,
    onClick: () -> Unit,
    onSettled: () -> Unit = {},
) {
    val shape = RoundedCornerShape(PosterCorner)
    Box(
        modifier = Modifier
            .width(PosterWidth)
            .aspectRatio(2F / 3F)
            .border(PosterBorder, storyBackground(), shape)
            .clip(shape)
            .background(TraktTheme.colors.textPrimary.copy(alpha = 0.1F))
            .onClick(onClick = onClick),
    ) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { onSettled() },
            onError = { onSettled() },
            modifier = Modifier.matchParentSize(),
        )
    }
}

@Composable
private fun storyBackground(): Color {
    return TraktTheme.colors.commentContainer
}

@Composable
private fun rememberAppLocale(): Locale {
    return remember(LocalConfiguration.current) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }
}

@Composable
private fun rememberListFormat(items: List<String>): String {
    val locale = rememberAppLocale()
    return remember(items, locale) { ListFormatter.getInstance(locale).format(items) }
}

@Composable
private fun rememberNumberFormat(value: Int): String {
    val locale = rememberAppLocale()
    return remember(value, locale) { NumberFormat.getInstance(locale).format(value) }
}

@PreviewTraktLightDark
@Composable
private fun PreviewMatch() {
    TraktThemePreview {
        MatchContent(
            match = MediaMatch(
                score = 82,
                taste = persistentListOf(
                    MediaMatch.Taste(slug = "heist", label = "Heist"),
                    MediaMatch.Taste(slug = "crime", label = "Crime"),
                ),
            ),
            media = MatchMedia(ratingPercent = 86, votes = 12_400, release = null),
            avatarUrl = null,
            reasons = persistentListOf(),
            reasonsLoading = LoadingState.Done,
            vip = true,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewHype() {
    TraktThemePreview {
        MatchContent(
            match = MediaMatch(
                score = 88,
                kind = MediaMatch.Kind.Hype,
                reasons = MediaMatch.HypeReasons(
                    series = MediaMatch.Series(
                        films = persistentListOf(
                            MediaMatch.Film(id = TraktId(1), slug = "dune", title = "Dune", stars = 9),
                            MediaMatch.Film(id = TraktId(2), slug = "dune-2", title = "Dune: Part Two", stars = 8),
                        ),
                        usual = MediaMatch.Usual.Above,
                    ),
                    listsTop = 5,
                ),
            ),
            media = MatchMedia(ratingPercent = null, votes = 0, release = LocalDate.of(2026, 12, 18)),
            avatarUrl = null,
            reasons = persistentListOf(),
            reasonsLoading = LoadingState.Idle,
            vip = true,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewNotYourUsual() {
    TraktThemePreview {
        MatchContent(
            match = MediaMatch(
                score = 18,
                taste = persistentListOf(
                    MediaMatch.Taste(slug = "heist", label = "Heist"),
                    MediaMatch.Taste(slug = "crime", label = "Crime"),
                ),
            ),
            media = MatchMedia(ratingPercent = 62, votes = 300, release = null),
            avatarUrl = null,
            reasons = persistentListOf(),
            reasonsLoading = LoadingState.Idle,
            vip = false,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewNotForYou() {
    TraktThemePreview {
        MatchContent(
            match = MediaMatch(
                score = 5,
                taste = persistentListOf(
                    MediaMatch.Taste(slug = "heist", label = "Heist"),
                ),
            ),
            media = MatchMedia(ratingPercent = 62, votes = 300, release = null),
            avatarUrl = null,
            reasons = persistentListOf(),
            reasonsLoading = LoadingState.Idle,
            vip = false,
        )
    }
}
