package tv.trakt.trakt.core.summary.ui.views.insights

import android.icu.text.ListFormatter
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import tv.trakt.trakt.common.helpers.extensions.rememberPercentFormat
import tv.trakt.trakt.common.model.MediaMatch
import tv.trakt.trakt.common.model.MediaMatch.Kind
import tv.trakt.trakt.common.ui.theme.colors.Blue300
import tv.trakt.trakt.common.ui.theme.colors.Green400
import tv.trakt.trakt.common.ui.theme.colors.Orange200
import tv.trakt.trakt.common.ui.theme.colors.Orange300
import tv.trakt.trakt.common.ui.theme.colors.Orange400
import tv.trakt.trakt.common.ui.theme.colors.Yellow300
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme
import java.util.Locale

internal const val LIKED_ON_TRAKT_FROM = 70
internal const val LOVED_ON_TRAKT_FROM = 80
internal const val LIKED_ON_TRAKT_MIN_VOTES = 500

private const val MAX_HEADLINE_GENRES = 2

internal enum class MatchTier(
    val sweep: Float,
) {
    NotYourUsual(sweep = 0.12F),
    Maybe(sweep = 0.45F),
    GoodFit(sweep = 0.75F),
    TopPick(sweep = 1F),
    ;

    companion object {
        fun of(
            score: Int?,
            kind: Kind,
        ): MatchTier? {
            if (score == null) return null
            val cutoffs = when (kind) {
                Kind.Match -> listOf(30, 70, 90)
                Kind.Hype -> listOf(40, 70, 85)
            }
            return entries[cutoffs.count { score >= it }]
        }
    }
}

@StringRes
internal fun MatchTier.labelRes(kind: Kind): Int {
    return when (this) {
        MatchTier.NotYourUsual -> {
            R.string.match_tier_not_your_usual
        }
        MatchTier.Maybe -> {
            R.string.match_tier_maybe
        }
        MatchTier.GoodFit -> {
            when (kind) {
                Kind.Match -> R.string.match_tier_good_fit
                Kind.Hype -> R.string.hype_tier_looking_good
            }
        }
        MatchTier.TopPick -> {
            when (kind) {
                Kind.Match -> R.string.match_tier_top_pick
                Kind.Hype -> R.string.hype_tier_cant_wait
            }
        }
    }
}

@Composable
internal fun MatchTier.color(kind: Kind): Color {
    return when (this) {
        MatchTier.NotYourUsual -> TraktTheme.colors.textSecondary.copy(alpha = 0.7F)
        MatchTier.Maybe -> if (kind == Kind.Hype) Orange200 else Blue300
        MatchTier.GoodFit -> if (kind == Kind.Hype) Orange300 else Green400
        MatchTier.TopPick -> if (kind == Kind.Hype) Orange400 else Yellow300
    }
}

internal fun isLikedOnTrakt(
    ratingPercent: Int?,
    votes: Int,
): Boolean {
    return ratingPercent != null &&
        votes >= LIKED_ON_TRAKT_MIN_VOTES &&
        ratingPercent >= LIKED_ON_TRAKT_FROM
}

@Composable
internal fun matchHeadline(
    match: MediaMatch,
    ratingPercent: Int?,
    votes: Int,
): String? {
    val taste = tasteHeadline(match.taste.take(MAX_HEADLINE_GENRES).map { it.label })
    return when (match.kind) {
        Kind.Hype -> {
            seriesHeadline(match.reasons)
                ?: taste
                ?: match.reasons?.listsTop?.let { stringResource(R.string.text_headline_lists) }
        }
        Kind.Match -> {
            taste
                ?: ratingPercent
                    ?.takeIf { isLikedOnTrakt(it, votes) }
                    ?.let { stringResource(R.string.text_headline_rating, it.rememberPercentFormat()) }
        }
    }
}

@Composable
private fun seriesHeadline(reasons: MediaMatch.HypeReasons?): String? {
    val favorite = reasons?.series?.films
        ?.reduceOrNull { best, film -> if (film.stars >= best.stars) film else best }
        ?: return null
    return stringResource(R.string.text_headline_series_rated, favorite.title, favorite.stars.toString())
}

@Composable
private fun tasteHeadline(labels: List<String>): String? {
    val locale = remember(LocalConfiguration.current) {
        AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    }
    return when (labels.size) {
        0 -> {
            null
        }
        1 -> {
            stringResource(R.string.text_headline_genre, labels.first())
        }
        else -> {
            stringResource(
                R.string.text_headline_genres,
                ListFormatter.getInstance(locale).format(labels),
            )
        }
    }
}
