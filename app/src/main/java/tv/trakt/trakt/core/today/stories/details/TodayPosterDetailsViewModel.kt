package tv.trakt.trakt.core.today.stories.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.today.model.TodayMedia
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.ExternalRating
import tv.trakt.trakt.common.model.MediaMatch
import tv.trakt.trakt.common.model.Sentiments
import tv.trakt.trakt.core.today.usecases.GetTodayDetailsUseCase

@Suppress("UNCHECKED_CAST")
internal class TodayPosterDetailsViewModel(
    private val media: TodayMedia,
    private val getTodayDetailsUseCase: GetTodayDetailsUseCase,
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val initialState = TodayPosterDetailsState()

    private val ratingsState = MutableStateFlow(initialState.ratings)
    private val sentimentState = MutableStateFlow(initialState.sentiment)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val matchState = MutableStateFlow(initialState.match)
    private val matchLoadingState = MutableStateFlow(initialState.matchLoading)
    private val avatarState = MutableStateFlow(initialState.avatarUrl)

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch { loadMatch() }
        viewModelScope.launch {
            loadingState.update { Loading }

            listOf(
                launch { loadRatings() },
                launch { loadSentiment() },
            ).joinAll()

            loadingState.update { Done }
        }
    }

    private suspend fun loadRatings() {
        try {
            ratingsState.update { getTodayDetailsUseCase.getRatings(media) }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
        }
    }

    private suspend fun loadSentiment() {
        try {
            sentimentState.update { getTodayDetailsUseCase.getSentiment(media) }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
        }
    }

    private suspend fun loadMatch() {
        try {
            val user = sessionManager.getProfile()
            if (user?.isAnyVip != true) {
                return
            }

            avatarState.update { user.images?.avatar?.full }
            matchLoadingState.update { Loading }
            matchState.update { getTodayDetailsUseCase.getMatch(media) }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
        } finally {
            matchLoadingState.update { if (it == Loading) Done else it }
        }
    }

    val state = combine(
        ratingsState,
        sentimentState,
        loadingState,
        matchState,
        matchLoadingState,
        avatarState,
    ) { state ->
        TodayPosterDetailsState(
            ratings = state[0] as ExternalRating?,
            sentiment = state[1] as Sentiments?,
            loading = state[2] as LoadingState,
            match = state[3] as MediaMatch?,
            matchLoading = state[4] as LoadingState,
            avatarUrl = state[5] as String?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
