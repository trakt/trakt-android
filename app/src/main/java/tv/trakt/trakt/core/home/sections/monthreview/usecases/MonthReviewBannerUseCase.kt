package tv.trakt.trakt.core.home.sections.monthreview.usecases

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.first
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.helpers.extensions.toLocalDay
import tv.trakt.trakt.common.model.Images
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

private val KEY_MONTH_REVIEW_BANNER_DISMISSED = stringPreferencesKey("key_month_review_banner_dismissed")

private const val BANNER_DAYS = 7
private const val POSTER_COUNT = 3

internal class MonthReviewBannerUseCase(
    private val dataStore: DataStore<Preferences>,
    private val progressUseCase: LoadUserProgressUseCase,
) {
    suspend fun getBannerMonth(today: LocalDate): YearMonth? {
        if (today.dayOfMonth > BANNER_DAYS) return null

        val dismissed = dataStore.data.first()[KEY_MONTH_REVIEW_BANNER_DISMISSED]
        if (dismissed == monthKey(today)) return null

        return YearMonth.from(today).minusMonths(1)
    }

    suspend fun getBannerPosters(month: YearMonth): ImmutableList<String> {
        val movies = progressUseCase.loadLocalMovies().map { item ->
            PlayedTitle(
                poster = Images.forMovie(item.movie.ids.trakt).poster.firstOrNull(),
                plays = item.plays.count { it.isIn(month) },
            )
        }
        val shows = progressUseCase.loadLocalShows().map { item ->
            PlayedTitle(
                poster = Images.forShow(item.showId).poster.firstOrNull(),
                plays = item.seasons
                    .flatMap { it.episodes }
                    .sumOf { episode -> episode.plays.count { it.isIn(month) } },
            )
        }

        return (movies + shows)
            .filter { it.plays > 0 }
            .sortedByDescending { it.plays }
            .mapNotNull { it.poster }
            .take(POSTER_COUNT)
            .toImmutableList()
    }

    suspend fun dismissBanner(today: LocalDate): String {
        val key = monthKey(today)
        dataStore.edit { prefs ->
            prefs[KEY_MONTH_REVIEW_BANNER_DISMISSED] = key
        }
        return key
    }

    private fun monthKey(date: LocalDate): String {
        return "${date.year}-${date.monthValue}"
    }

    private fun Instant.isIn(month: YearMonth): Boolean {
        return YearMonth.from(toLocalDay()) == month
    }

    private class PlayedTitle(
        val poster: String?,
        val plays: Int,
    )
}
