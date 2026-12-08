package tv.trakt.trakt.core.summary.sentiment.views

import android.icu.text.ListFormatter
import androidx.appcompat.app.AppCompatDelegate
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W700
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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

private val SectionGap = 24.dp
private val ProfileGap = 16.dp
private val StoriesGap = 12.dp
private val StoriesTitleGap = 8.dp
private val StoryContentGap = 12.dp
private val StoryTextGap = 2.dp
private val StoryCorner = 12.dp
private val StoryPadding = 12.dp
private val StoryArtHeight = 52.dp
private val StorySkeletonHeight = 76.dp
private val BadgeSize = 44.dp
private val BadgeCorner = 100.dp
private val BadgePadding = 6.dp
private val PosterWidth = 32.dp
private val PosterOverlap = (-10).dp
private val PosterCorner = 4.dp
private val PosterBorder = 2.dp
private val PosterStarsPadding = 2.dp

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
            media = media,
            avatarUrl = avatarUrl,
        )

        when (match.kind) {
            MediaMatch.Kind.Hype -> HypeStories(
                match = match,
                release = media.release,
                storyColor = storyColor,
                onMovieClick = onMovieClick,
            )
            MediaMatch.Kind.Match -> MatchStories(
                match = match,
                media = media,
                sources = reasons.take(MAX_POSTERS),
                sourcesLoading = reasonsLoading == LoadingState.Loading,
                storyColor = storyColor,
                onMovieClick = onMovieClick,
                onShowClick = onShowClick,
            )
        }

        if (!vip) {
            upsell()
        }
    }
}

@Composable
private fun MatchProfile(
    match: MediaMatch,
    media: MatchMedia,
    avatarUrl: String?,
) {
    Column(verticalArrangement = spacedBy(ProfileGap)) {
        Row(
            horizontalArrangement = spacedBy(ProfileGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MatchRing(
                score = match.score,
                kind = match.kind,
                avatarUrl = avatarUrl,
                size = MatchRingSize.Drawer,
            )
            MatchTierHeading(
                score = match.score,
                kind = match.kind,
                headline = matchHeadline(
                    match = match,
                    ratingPercent = media.ratingPercent,
                    votes = media.votes,
                ),
                size = MatchTierHeadingSize.Drawer,
                modifier = Modifier.weight(1F),
            )
        }
        MatchTierLadder(
            score = match.score,
            kind = match.kind,
        )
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
                InsightsStory(
                    title = stringResource(R.string.text_match_because_liked),
                    detail = rememberListFormat(sources.mapNotNull { it.movie?.title ?: it.show?.title }),
                ) {
                    sources.forEach { source ->
                        val movie = source.movie
                        val show = source.show
                        StoryPoster(
                            url = movie?.images?.getPosterUrl() ?: show?.images?.getPosterUrl(),
                            stars = source.stars,
                            onClick = {
                                when {
                                    movie != null -> onMovieClick(movie.ids.trakt)
                                    show != null -> onShowClick(show.ids.trakt)
                                }
                            },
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
                                stars = film.stars,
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
    art: @Composable RowScope.() -> Unit,
) {
    Row(
        horizontalArrangement = spacedBy(StoryContentGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(StoryCorner))
            .background(TraktTheme.colors.textPrimary.copy(alpha = 0.05F))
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
        Column(verticalArrangement = spacedBy(StoryTextGap)) {
            Text(
                text = title,
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W700),
            )
            Text(
                text = detail,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmaller,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InsightsStorySkeleton() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(StorySkeletonHeight)
            .clip(RoundedCornerShape(StoryCorner))
            .background(TraktTheme.colors.skeletonContainer),
    )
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
    stars: Int?,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(PosterCorner)
    Box(
        modifier = Modifier
            .width(PosterWidth)
            .aspectRatio(2F / 3F)
            .border(PosterBorder, TraktTheme.colors.backgroundPrimary, shape)
            .clip(shape)
            .background(TraktTheme.colors.textPrimary.copy(alpha = 0.1F))
            .onClick(onClick = onClick),
    ) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        if (stars != null) {
            Text(
                text = stars.toString(),
                color = Color.White,
                style = TraktTheme.typography.meta.copy(fontSize = 10.sp, fontWeight = W700),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75F))))
                    .padding(vertical = PosterStarsPadding),
            )
        }
    }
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
private fun PreviewLow() {
    TraktThemePreview {
        MatchContent(
            match = MediaMatch(score = 18),
            media = MatchMedia(ratingPercent = 62, votes = 300, release = null),
            avatarUrl = null,
            reasons = persistentListOf(),
            reasonsLoading = LoadingState.Idle,
            vip = false,
        )
    }
}
