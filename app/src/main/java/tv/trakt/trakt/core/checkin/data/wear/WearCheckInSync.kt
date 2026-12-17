package tv.trakt.trakt.core.checkin.data.wear

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_NOT_FOUND
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.helpers.extensions.stripMarkdown
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.core.checkin.data.CheckInManager
import tv.trakt.trakt.core.checkin.model.CheckInState
import tv.trakt.trakt.core.checkin.model.afterCredits
import tv.trakt.trakt.core.trivia.usecases.GetTriviaUseCase

// A data item holds at most 100 KB, so only the first facts travel to the watch.
private const val TRIVIA_LIMIT = 20

internal class WearCheckInSync(
    private val appContext: Context,
    private val checkInManager: CheckInManager,
    private val sessionManager: SessionManager,
    private val getTriviaUseCase: GetTriviaUseCase,
    private val loadUserRatingsUseCase: LoadUserRatingsUseCase,
    private val dataChanges: DataChanges,
) {
    private val checkInUri = Uri.Builder()
        .scheme(PutDataRequest.WEAR_URI_SCHEME)
        .path(WearCheckIn.PATH)
        .build()

    suspend fun observe() {
        checkInManager.observe()
            // A fresh process starts idle before it knows about a running check-in,
            // and must not clear the one the watch is showing.
            .dropWhile { it is CheckInState.Idle }
            .distinctUntilChangedBy { it.toWearCheckIn() }
            .collectLatest { state ->
                val checkIn = state.toWearCheckIn()
                if (checkIn == null) {
                    push(null)
                    return@collectLatest
                }

                push(checkIn.copy(rating = getRating(state)))

                val trivia = getTrivia(state)
                merge(flowOf(Unit), dataChanges.observe(Kind.Ratings).map { })
                    .collect {
                        push(checkIn.copy(trivia = trivia, rating = getRating(state)))
                    }
            }
    }

    suspend fun clearIfIdle() {
        if (!checkInManager.isActive()) {
            push(null)
        }
    }

    private suspend fun getRating(state: CheckInState): Int {
        return try {
            val rating = when (state) {
                is CheckInState.ActiveMovie -> {
                    val ratings = when {
                        loadUserRatingsUseCase.isMoviesLoaded() -> loadUserRatingsUseCase.loadLocalMovies()
                        else -> loadUserRatingsUseCase.loadMovies()
                    }
                    ratings[state.movie.ids.trakt]
                }
                is CheckInState.ActiveEpisode -> {
                    val ratings = when {
                        loadUserRatingsUseCase.isEpisodesLoaded() -> loadUserRatingsUseCase.loadLocalEpisodes()
                        else -> loadUserRatingsUseCase.loadEpisodes()
                    }
                    ratings[state.episode.ids.trakt]
                }
                CheckInState.Idle, CheckInState.Loading, is CheckInState.Error -> {
                    null
                }
            }
            rating?.rating ?: 0
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
            0
        }
    }

    private suspend fun getTrivia(state: CheckInState): List<String> {
        if (sessionManager.getProfile()?.isAnyVip != true) {
            return emptyList()
        }

        return try {
            val trivia = when (state) {
                is CheckInState.ActiveMovie -> {
                    getTriviaUseCase.getTrivia(state.movie.ids.trakt, MediaType.Movie)
                }
                is CheckInState.ActiveEpisode -> {
                    getTriviaUseCase.getTrivia(state.show.ids.trakt, MediaType.Show)
                }
                CheckInState.Idle, CheckInState.Loading, is CheckInState.Error -> {
                    return emptyList()
                }
            }

            trivia.facts
                .filterNot { it.spoiler }
                .take(TRIVIA_LIMIT)
                .map { it.text.stripMarkdown() }
        } catch (error: Exception) {
            error.rethrowCancellation {
                if (error.getHttpCode() != HTTP_ERROR_NOT_FOUND) {
                    Timber.recordError(error)
                }
            }
            emptyList()
        }
    }

    private suspend fun push(checkIn: WearCheckIn?) {
        val dataClient = Wearable.getDataClient(appContext)
        try {
            if (checkIn == null) {
                dataClient.deleteDataItems(checkInUri).await()
                return
            }

            val request = PutDataRequest.create(WearCheckIn.PATH)
                .setData(checkIn.encode())
                .setUrgent()
            dataClient.putDataItem(request).await()
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.d(error, "Check-in not synced to the watch")
            }
        }
    }
}

private fun CheckInState.toWearCheckIn(): WearCheckIn? {
    return when (this) {
        is CheckInState.ActiveMovie -> {
            WearCheckIn(
                title = movie.title,
                startedAtMillis = startedAt.toEpochMilli(),
                expiresAtMillis = expiresAt.toEpochMilli(),
                endsAtMillis = endsAt.toEpochMilli(),
                afterCredits = afterCredits,
                fanartUrl = movie.images?.getFanartUrl(Images.Size.Thumb),
            )
        }
        is CheckInState.ActiveEpisode -> {
            WearCheckIn(
                title = show.title,
                startedAtMillis = startedAt.toEpochMilli(),
                expiresAtMillis = expiresAt.toEpochMilli(),
                endsAtMillis = endsAt.toEpochMilli(),
                season = episode.season,
                episode = episode.number,
                fanartUrl = show.images?.getFanartUrl(Images.Size.Thumb),
            )
        }
        CheckInState.Idle, CheckInState.Loading, is CheckInState.Error -> {
            null
        }
    }
}
