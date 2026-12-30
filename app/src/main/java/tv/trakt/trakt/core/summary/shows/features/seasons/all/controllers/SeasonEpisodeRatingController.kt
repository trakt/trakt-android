package tv.trakt.trakt.core.summary.shows.features.seasons.all.controllers

import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.ChangeOrigin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.ratings.UserRating
import tv.trakt.trakt.core.ratings.usecases.ScheduleRatingUseCase
import kotlin.time.Duration.Companion.milliseconds

private const val RATING_SOURCE = "seasons-drawer"

@OptIn(FlowPreview::class)
internal class SeasonEpisodeRatingController(
    private val scope: CoroutineScope,
    private val scheduleRatingUseCase: ScheduleRatingUseCase,
    private val loadUserRatingsUseCase: LoadUserRatingsUseCase,
    private val sessionManager: SessionManager,
    dataChanges: DataChanges,
) {
    private val ratingsState =
        MutableStateFlow<ImmutableMap<TraktId, UserRating>>(persistentMapOf())

    val ratings: StateFlow<ImmutableMap<TraktId, UserRating>> = ratingsState.asStateFlow()

    private val origin = ChangeOrigin.unique()

    private var loadJob: Job? = null

    init {
        loadRatings()
        dataChanges.observe(Kind.Ratings, exclude = origin)
            .debounce(200.milliseconds)
            .onEach { loadRatings() }
            .launchIn(scope)
    }

    private fun loadRatings() {
        val initial = ratingsState.value
        loadJob?.cancel()
        loadJob = scope.launch {
            if (!sessionManager.isAuthenticated()) {
                return@launch
            }
            try {
                if (!loadUserRatingsUseCase.isEpisodesLoaded()) {
                    loadUserRatingsUseCase.loadEpisodes()
                }
                val loaded = loadUserRatingsUseCase.loadLocalEpisodes()
                ratingsState.update { current ->
                    val editedIds = (initial.keys + current.keys)
                        .filter { initial[it] != current[it] }
                        .toSet()
                    val edited = current.filterKeys { it in editedIds }
                    (loaded - editedIds + edited).toImmutableMap()
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    fun setRating(
        episodeId: TraktId,
        newRating: Int?,
    ) {
        if (ratingsState.value[episodeId]?.rating == newRating) {
            return
        }

        ratingsState.update { ratings ->
            val updated = when (newRating) {
                null -> {
                    ratings - episodeId
                }
                else -> {
                    ratings + (
                        episodeId to UserRating(
                            mediaId = episodeId,
                            mediaType = MediaType.Episode,
                            rating = newRating,
                        )
                    )
                }
            }
            updated.toImmutableMap()
        }

        scheduleRatingUseCase.schedule(
            mediaId = episodeId,
            mediaType = MediaType.Episode,
            rating = newRating ?: 0, // A rating of 0 indicates removal of rating
            source = RATING_SOURCE,
            origin = origin,
        )
    }
}
