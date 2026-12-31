package tv.trakt.trakt.wear.core.checkin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.reactions.MediaReaction
import tv.trakt.trakt.wear.core.checkin.data.WearCheckInRepository

@Suppress("UNCHECKED_CAST")
internal class CheckInViewModel(
    private val repository: WearCheckInRepository,
) : ViewModel() {
    private val initialState = CheckInState()

    private val checkInState = MutableStateFlow(initialState.checkIn)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val stoppingState = MutableStateFlow(initialState.stopping)
    private val reactionPendingState = MutableStateFlow(initialState.reactionPending)

    init {
        observeCheckIn()
    }

    private fun observeCheckIn() {
        repository.observe()
            .onEach { checkIn ->
                checkInState.update { checkIn }
                loadingState.update { LoadingState.Done }
            }
            .launchIn(viewModelScope)
    }

    fun refresh() {
        viewModelScope.launch {
            repository.requestRefresh()
        }
    }

    fun rate(rating: Int) {
        checkInState.update { it?.copy(rating = rating) }
        viewModelScope.launch {
            if (repository.requestRate(rating)) {
                return@launch
            }

            val synced = repository.getSyncedCheckIn() ?: return@launch
            checkInState.update {
                if (it?.rating == rating) it.copy(rating = synced.rating) else it
            }
        }
    }

    fun toggleFavorite() {
        val favorite = checkInState.value?.favorite?.not() ?: return

        checkInState.update { it?.copy(favorite = favorite) }
        viewModelScope.launch {
            if (repository.requestFavorite(favorite)) {
                return@launch
            }

            val synced = repository.getSyncedCheckIn() ?: return@launch
            checkInState.update {
                if (it?.favorite == favorite) it.copy(favorite = synced.favorite) else it
            }
        }
    }

    fun toggleReaction(reaction: MediaReaction) {
        if (reactionPendingState.value != null) {
            return
        }

        val current = checkInState.value?.reactions ?: return
        val isRemoving = reaction.value in current
        if (!isRemoving && current.size >= MediaReaction.MAX_PER_MEDIA) {
            return
        }

        val picked = when {
            isRemoving -> current - reaction.value
            else -> current + reaction.value
        }

        // Shown at once, then replaced by what the phone holds, or rolled back when it does not answer.
        checkInState.update { it?.copy(reactions = picked) }
        reactionPendingState.update { reaction }
        viewModelScope.launch {
            try {
                val confirmed = repository.requestReactions(picked)
                checkInState.update { it?.copy(reactions = confirmed ?: current) }
            } finally {
                reactionPendingState.update { null }
            }
        }
    }

    fun stopCheckIn() {
        if (stoppingState.value) {
            return
        }

        stoppingState.update { true }
        viewModelScope.launch {
            try {
                repository.requestStop()
            } finally {
                stoppingState.update { false }
            }
        }
    }

    val state = combine(
        checkInState,
        loadingState,
        stoppingState,
        reactionPendingState,
    ) { state ->
        CheckInState(
            checkIn = state[0] as WearCheckIn?,
            loading = state[1] as LoadingState,
            stopping = state[2] as Boolean,
            reactionPending = state[3] as MediaReaction?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
