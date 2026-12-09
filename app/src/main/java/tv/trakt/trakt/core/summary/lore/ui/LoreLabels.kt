package tv.trakt.trakt.core.summary.lore.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.lore.MediaLore
import tv.trakt.trakt.resources.R

@Composable
@ReadOnlyComposable
private fun countLabel(
    count: Int,
    one: Int,
    other: Int,
): String {
    return when (count) {
        1 -> stringResource(one, count)
        else -> stringResource(other, count)
    }
}

@Composable
@ReadOnlyComposable
private fun pairLabel(
    first: String,
    second: String,
): String {
    return stringResource(R.string.text_recap_meta_pair, first, second)
        .replace("·", "•")
}

@Composable
@ReadOnlyComposable
private fun earlierChipLabels(lore: MediaLore): List<String> {
    val filmCount = lore.earlier.size
    val showCount = lore.shows.size

    val filmsLabel = when {
        filmCount == 0 -> {
            null
        }
        showCount == 0 -> {
            countLabel(
                count = filmCount,
                one = R.string.text_movie_lore_earlier_films_one,
                other = R.string.text_movie_lore_earlier_films_other,
            )
        }
        else -> {
            countLabel(
                count = filmCount,
                one = R.string.text_movie_lore_films_count_one,
                other = R.string.text_movie_lore_films_count_other,
            )
        }
    }
    val showsLabel = when {
        showCount == 0 -> {
            null
        }
        else -> {
            countLabel(
                count = showCount,
                one = R.string.text_movie_lore_shows_count_one,
                other = R.string.text_movie_lore_shows_count_other,
            )
        }
    }
    return listOfNotNull(filmsLabel, showsLabel)
}

@Composable
@ReadOnlyComposable
internal fun earlierTitlesLabel(lore: MediaLore): String? {
    val labels = earlierChipLabels(lore)
    return when (labels.size) {
        0 -> null
        1 -> labels.first()
        else -> pairLabel(first = labels[0], second = labels[1])
    }
}

@Composable
@ReadOnlyComposable
internal fun heroLabel(lore: MediaLore): String? {
    val labels = listOfNotNull(lore.kind?.let { kindLabel(it) }) + earlierChipLabels(lore)
    return labels.reduceOrNull { first, second -> pairLabel(first, second) }
}

@Composable
@ReadOnlyComposable
private fun kindLabel(kind: MediaLore.Kind): String {
    return stringResource(
        when (kind) {
            MediaLore.Kind.Series -> R.string.text_movie_lore_kind_series
            MediaLore.Kind.Adaptation -> R.string.text_movie_lore_kind_adaptation
            MediaLore.Kind.RichWorld -> R.string.text_movie_lore_kind_rich_world
            MediaLore.Kind.TrueStory -> R.string.text_movie_lore_kind_true_story
            MediaLore.Kind.Standalone -> R.string.text_movie_lore_kind_standalone
        },
    )
}

@Composable
@ReadOnlyComposable
internal fun lockedTease(locked: MediaLore.Locked): String? {
    val loreLabel = locked.lore.takeIf { it > 0 }?.let {
        countLabel(
            count = it,
            one = R.string.text_movie_lore_things_to_know_one,
            other = R.string.text_movie_lore_things_to_know_other,
        )
    }
    val previouslyLabel = locked.previously.takeIf { it > 0 }?.let {
        countLabel(
            count = it,
            one = R.string.text_movie_lore_previously_recapped_one,
            other = R.string.text_movie_lore_previously_recapped_other,
        )
    }

    return when {
        loreLabel != null && previouslyLabel != null -> pairLabel(loreLabel, previouslyLabel)
        else -> loreLabel ?: previouslyLabel
    }
}

@Composable
@ReadOnlyComposable
internal fun answerLabel(
    verdict: MediaLore.Verdict,
    totalCount: Int,
    unseenCount: Int,
): String {
    if (verdict == MediaLore.Verdict.NotNeeded || totalCount == 0) {
        return stringResource(R.string.text_movie_lore_answer_not_needed)
    }
    if (unseenCount == 0) {
        return stringResource(R.string.text_movie_lore_answer_ready)
    }

    return when (verdict) {
        MediaLore.Verdict.Required -> {
            when (unseenCount) {
                1 -> stringResource(R.string.text_movie_lore_answer_required_one)
                2 -> stringResource(R.string.text_movie_lore_answer_required_two)
                else -> stringResource(R.string.text_movie_lore_answer_required_other, unseenCount)
            }
        }
        MediaLore.Verdict.Helpful, MediaLore.Verdict.NotNeeded -> {
            when (unseenCount) {
                1 -> stringResource(R.string.text_movie_lore_answer_helpful_one)
                2 -> stringResource(R.string.text_movie_lore_answer_helpful_two)
                else -> stringResource(R.string.text_movie_lore_answer_helpful_other, unseenCount)
            }
        }
    }
}

@Composable
@ReadOnlyComposable
internal fun signedOutLabel(
    mustWatchCount: Int,
    optionalCount: Int,
    hasShows: Boolean,
): String {
    return when (mustWatchCount) {
        0 -> {
            stringResource(R.string.text_movie_lore_progress_signed_out_none, optionalCount)
        }
        1 -> {
            stringResource(
                if (hasShows) {
                    R.string.text_movie_lore_progress_signed_out_one_titles
                } else {
                    R.string.text_movie_lore_progress_signed_out_one
                },
                optionalCount,
            )
        }
        else -> {
            stringResource(
                if (hasShows) {
                    R.string.text_movie_lore_progress_signed_out_other_titles
                } else {
                    R.string.text_movie_lore_progress_signed_out_other
                },
                mustWatchCount,
                optionalCount,
            )
        }
    }
}

@Composable
@ReadOnlyComposable
internal fun optionalTitlesLabel(
    count: Int,
    hasShows: Boolean,
): String {
    return when {
        hasShows -> {
            countLabel(
                count = count,
                one = R.string.text_movie_lore_optional_titles_one,
                other = R.string.text_movie_lore_optional_titles_other,
            )
        }
        else -> {
            countLabel(
                count = count,
                one = R.string.text_movie_lore_optional_films_one,
                other = R.string.text_movie_lore_optional_films_other,
            )
        }
    }
}

@Composable
@ReadOnlyComposable
internal fun noSpoilersLabel(type: MediaType): String {
    return stringResource(
        when (type) {
            MediaType.Show -> R.string.text_show_lore_no_spoilers
            MediaType.Movie, MediaType.Season, MediaType.Episode -> R.string.text_movie_lore_no_spoilers
        },
    )
}

@Composable
@ReadOnlyComposable
internal fun emptyLoreLabel(type: MediaType): String {
    return stringResource(
        when (type) {
            MediaType.Show -> R.string.text_show_lore_empty
            MediaType.Movie, MediaType.Season, MediaType.Episode -> R.string.text_movie_lore_empty
        },
    )
}

@Composable
@ReadOnlyComposable
internal fun upsellLabel(
    type: MediaType,
    hasEarlier: Boolean,
): String {
    if (hasEarlier) {
        return stringResource(R.string.text_movie_lore_upsell_with_earlier)
    }
    return stringResource(
        when (type) {
            MediaType.Show -> R.string.text_show_lore_upsell
            MediaType.Movie, MediaType.Season, MediaType.Episode -> R.string.text_movie_lore_upsell
        },
    )
}
