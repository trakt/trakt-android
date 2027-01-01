package tv.trakt.trakt.core.checkin.data.wear

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserFavoritesUseCase
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.data.local.UserMediaReactionsLocalSource
import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_NOT_FOUND
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.helpers.extensions.stripMarkdown
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.core.checkin.data.CheckInManager
import tv.trakt.trakt.core.checkin.model.CheckInState
import tv.trakt.trakt.core.checkin.model.afterCredits
import tv.trakt.trakt.core.checkin.model.reactionsTarget
import tv.trakt.trakt.core.reactions.media.usecases.LoadUserMediaReactionsUseCase
import tv.trakt.trakt.core.trivia.usecases.GetTriviaUseCase
import kotlin.time.Duration.Companion.milliseconds

// A data item holds at most 100 KB, so only the first facts travel to the watch.
private const val TRIVIA_LIMIT = 20

private val CHANGES_DEBOUNCE = 300.milliseconds

internal class WearCheckInSync(
    private val appContext: Context,
    private val checkInManager: CheckInManager,
    private val sessionManager: SessionManager,
    private val getTriviaUseCase: GetTriviaUseCase,
    private val loadUserRatingsUseCase: LoadUserRatingsUseCase,
    private val loadUserFavoritesUseCase: LoadUserFavoritesUseCase,
    private val loadUserReactionsUseCase: LoadUserMediaReactionsUseCase,
    private val userReactionsLocalSource: UserMediaReactionsLocalSource,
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

                // User data and trivia cost requests, so they load only for phones paired with the watch app.
                observeWatchApp().collectLatest { installed ->
                    if (installed) {
                        syncActive(checkIn, state)
                    }
                }
            }
    }

    @OptIn(FlowPreview::class)
    private suspend fun syncActive(
        checkIn: WearCheckIn,
        state: CheckInState,
    ) {
        push(checkIn.withUserData(state))

        val trivia = getTrivia(state)
        merge(
            dataChanges.observe(Kind.Ratings, Kind.Favorites).map { },
            userReactionsLocalSource.observeUpdates().map { },
        )
            // One action on the watch can write twice, and the watch should only see the result.
            .debounce(CHANGES_DEBOUNCE)
            .onStart { emit(Unit) }
            .collect {
                push(checkIn.copy(trivia = trivia).withUserData(state))
            }
    }

    private fun observeWatchApp(): Flow<Boolean> {
        val capabilityClient = Wearable.getCapabilityClient(appContext)
        return callbackFlow {
            val listener = CapabilityClient.OnCapabilityChangedListener { trySend(Unit) }
            capabilityClient.addListener(listener, WearCheckIn.CAPABILITY).await()
            trySend(Unit)

            awaitClose { capabilityClient.removeListener(listener) }
        }.map {
            // Watches out of reach count too, because data items reach them once they reconnect.
            capabilityClient
                .getCapability(WearCheckIn.CAPABILITY, CapabilityClient.FILTER_ALL)
                .await()
                .nodes
                .isNotEmpty()
        }.catch { error ->
            Timber.d(error, "Watch lookup is not available")
            emit(false)
        }.distinctUntilChanged()
    }

    suspend fun clearIfIdle() {
        if (!checkInManager.isActive()) {
            push(null)
        }
    }

    private suspend fun WearCheckIn.withUserData(state: CheckInState): WearCheckIn {
        return copy(
            rating = getRating(state),
            favorite = getFavorite(state),
            reactions = getReactions(state),
        )
    }

    private suspend fun getFavorite(state: CheckInState): Boolean {
        if (state !is CheckInState.ActiveMovie) {
            return false
        }

        return try {
            val favorites = when {
                loadUserFavoritesUseCase.isMoviesLoaded() -> loadUserFavoritesUseCase.loadLocalMovies()
                else -> loadUserFavoritesUseCase.loadMovies()
            }
            favorites.any { it.id == state.movie.ids.trakt }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
            false
        }
    }

    private suspend fun getReactions(state: CheckInState): List<String> {
        val target = state.reactionsTarget ?: return emptyList()

        return try {
            val reactions = when {
                loadUserReactionsUseCase.isLoaded(target) -> loadUserReactionsUseCase.loadLocalReactions(target)
                else -> loadUserReactionsUseCase.loadReactions(target)
            }
            reactions
                .map { it.reaction.value }
                .distinct()
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
            emptyList()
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
                canFavorite = true,
                canReact = true,
                fanartUrl = movie.images?.getFanartUrl(),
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
                fanartUrl = show.images?.getFanartUrl(),
            )
        }
        CheckInState.Idle, CheckInState.Loading, is CheckInState.Error -> {
            null
        }
    }
}
