package tv.trakt.trakt.core.summary.people.episodes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.core.user.CollectionStateProvider
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.core.people.usecases.GetPersonShowEpisodesUseCase
import tv.trakt.trakt.core.summary.people.model.PersonEpisodeCredit

@Suppress("UNCHECKED_CAST")
internal class PersonEpisodesViewModel(
    private val target: PersonEpisodesTarget,
    private val getPersonShowEpisodesUseCase: GetPersonShowEpisodesUseCase,
    private val collectionStateProvider: CollectionStateProvider,
    analytics: Analytics,
) : ViewModel() {
    private val initialState = PersonEpisodesState()

    private val episodesState = MutableStateFlow(initialState.episodes)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val errorState = MutableStateFlow(initialState.error)

    init {
        loadData()
        collectionStateProvider.launchIn(viewModelScope)
        analytics.logPersonEpisodes()
    }

    private fun loadData() {
        viewModelScope.launch {
            loadingState.update { Loading }
            try {
                episodesState.update {
                    getPersonShowEpisodesUseCase.getEpisodes(
                        personId = target.personId,
                        showId = target.show.ids.trakt,
                        position = target.position,
                    )
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                loadingState.update { Done }
            }
        }
    }

    val state = combine(
        episodesState,
        loadingState,
        errorState,
        collectionStateProvider.stateFlow,
    ) { state ->
        PersonEpisodesState(
            episodes = state[0] as ImmutableList<PersonEpisodeCredit>?,
            loading = state[1] as LoadingState,
            error = state[2] as Exception?,
            collection = state[3] as UserCollectionState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
