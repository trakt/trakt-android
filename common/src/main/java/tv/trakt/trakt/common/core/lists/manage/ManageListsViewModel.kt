package tv.trakt.trakt.common.core.lists.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.lists.manage.ManageListsTarget.EpisodeTarget
import tv.trakt.trakt.common.core.lists.manage.ManageListsTarget.MovieTarget
import tv.trakt.trakt.common.core.lists.manage.ManageListsTarget.SeasonTarget
import tv.trakt.trakt.common.core.lists.manage.ManageListsTarget.ShowTarget
import tv.trakt.trakt.common.core.lists.usecases.AddPersonalListItemUseCase
import tv.trakt.trakt.common.core.lists.usecases.GetCollaborationsListsUseCase
import tv.trakt.trakt.common.core.lists.usecases.GetListDetailsUseCase
import tv.trakt.trakt.common.core.lists.usecases.ListItemLimitException
import tv.trakt.trakt.common.core.lists.usecases.RemovePersonalListItemUseCase
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserListsUseCase
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.errors.GlobalErrorsManager
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.lists.CustomListMinimal

@Suppress("UNCHECKED_CAST")
class ManageListsViewModel(
    private val target: ManageListsTarget,
    private val sessionManager: SessionManager,
    private val loadListsUseCase: LoadUserListsUseCase,
    private val addListItemUseCase: AddPersonalListItemUseCase,
    private val removeListItemUseCase: RemovePersonalListItemUseCase,
    private val getListDetailsUseCase: GetListDetailsUseCase,
    private val getCollaborationsUseCase: GetCollaborationsListsUseCase,
    private val dataChanges: DataChanges,
    private val errorsManager: GlobalErrorsManager,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = ManageListsState()

    private val listsState = MutableStateFlow(initialState.lists)
    private val collaborationsState = MutableStateFlow(initialState.collaborations)
    private val listedIdsState = MutableStateFlow(initialState.listedIds)
    private val togglingState = MutableStateFlow(initialState.toggling)
    private val openingState = MutableStateFlow(initialState.opening)
    private val userState = MutableStateFlow(initialState.user)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val errorState = MutableStateFlow(initialState.error)

    private val openListFlow = MutableSharedFlow<CustomList>(replay = 0)
    val openListEvents = openListFlow.asSharedFlow()

    private val itemLimitFlow = MutableSharedFlow<ListItemLimitException>(replay = 0)
    val itemLimitEvents = itemLimitFlow.asSharedFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            val user = sessionManager.getProfile()
                .also { user -> userState.update { user } }
                ?: return@launch

            try {
                loadingState.update { LoadingState.Loading }

                if (!loadListsUseCase.isLoaded()) {
                    loadListsUseCase.loadLists()
                }

                val (ownLists, collaborationLists) = loadListsUseCase.loadLocalLists()
                    .values
                    .partition { it.ownerId == user.ids.trakt }

                listsState.update { ownLists.toImmutableList() }
                collaborationsState.update { collaborationLists.toImmutableList() }
                listedIdsState.update { loadListedIds() }

                listsState.update(::sortedByListed)
                collaborationsState.update(::sortedByListed)

                loadingState.update { LoadingState.Done }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                    loadingState.update { LoadingState.Idle }
                }
            }
        }
    }

    private suspend fun loadListedIds(): ImmutableSet<TraktId> {
        return when (target) {
            is MovieTarget -> loadListsUseCase.loadMovieLists(target.id)
            is ShowTarget -> loadListsUseCase.loadShowLists(target.id)
            is SeasonTarget -> loadListsUseCase.loadSeasonLists(target.id)
            is EpisodeTarget -> loadListsUseCase.loadEpisodeLists(target.id)
        }
    }

    fun toggleList(list: CustomListMinimal) {
        if (loadingState.value.isLoading ||
            togglingState.value.contains(list.id) ||
            userState.value == null
        ) {
            return
        }

        val listed = isListed(list.id)
        togglingState.update { (it + list.id).toImmutableSet() }

        viewModelScope.launch {
            try {
                when {
                    listed -> removeItem(list)
                    else -> addItem(list)
                }
                setListed(list.id, listed = !listed)
                dataChanges.notify(Kind.Lists)
                if (listed) analytics.lists.logListItemRemove() else analytics.lists.logListItemAdd()
            } catch (error: ListItemLimitException) {
                itemLimitFlow.emit(error)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (!errorsManager.tryEmitVipLimit(error)) {
                        errorState.update { error }
                        Timber.recordError(error)
                    }
                }
            } finally {
                togglingState.update { (it - list.id).toImmutableSet() }
            }
        }
    }

    fun openList(list: CustomListMinimal) {
        if (openingState.value != null) {
            return
        }

        openingState.update { list.id }

        viewModelScope.launch {
            try {
                val details = when (list.ownerId) {
                    userState.value?.ids?.trakt -> getListDetailsUseCase.getList(list.id)
                    else -> loadCollaborationList(list.id)
                }
                openListFlow.emit(details)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                openingState.update { null }
            }
        }
    }

    private suspend fun loadCollaborationList(listId: TraktId): CustomList {
        return getCollaborationsUseCase.getLocalLists().firstOrNull { it.ids.trakt == listId }
            ?: getCollaborationsUseCase.getLists().firstOrNull { it.ids.trakt == listId }
            ?: error("Collaboration list $listId not found")
    }

    private suspend fun addItem(list: CustomListMinimal) {
        when (target) {
            is MovieTarget -> {
                addListItemUseCase.addMovie(
                    listId = list.id,
                    ownerId = list.ownerId,
                    movie = target.movie,
                )
            }
            is ShowTarget -> {
                addListItemUseCase.addShow(
                    listId = list.id,
                    ownerId = list.ownerId,
                    show = target.show,
                )
            }
            is SeasonTarget -> {
                addListItemUseCase.addSeason(
                    listId = list.id,
                    ownerId = list.ownerId,
                    seasonId = target.id,
                )
            }
            is EpisodeTarget -> {
                addListItemUseCase.addEpisode(
                    listId = list.id,
                    ownerId = list.ownerId,
                    episodeId = target.id,
                )
            }
        }
    }

    private suspend fun removeItem(list: CustomListMinimal) {
        when (target) {
            is MovieTarget -> {
                removeListItemUseCase.removeMovie(
                    listId = list.id,
                    ownerId = list.ownerId,
                    movieId = target.id,
                )
            }
            is ShowTarget -> {
                removeListItemUseCase.removeShow(
                    listId = list.id,
                    ownerId = list.ownerId,
                    showId = target.id,
                )
            }
            is SeasonTarget -> {
                removeListItemUseCase.removeSeason(
                    listId = list.id,
                    ownerId = list.ownerId,
                    seasonId = target.id,
                )
            }
            is EpisodeTarget -> {
                removeListItemUseCase.removeEpisode(
                    listId = list.id,
                    ownerId = list.ownerId,
                    episodeId = target.id,
                )
            }
        }
    }

    private fun sortedByListed(lists: ImmutableList<CustomListMinimal>): ImmutableList<CustomListMinimal> {
        return lists
            .sortedBy { if (isListed(it.id)) 0 else 1 }
            .toImmutableList()
    }

    private fun isListed(listId: TraktId): Boolean {
        return listedIdsState.value.contains(listId)
    }

    private fun setListed(
        listId: TraktId,
        listed: Boolean,
    ) {
        listedIdsState.update {
            when {
                listed -> (it + listId).toImmutableSet()
                else -> (it - listId).toImmutableSet()
            }
        }
    }

    val state = combine(
        userState,
        listsState,
        collaborationsState,
        listedIdsState,
        togglingState,
        openingState,
        loadingState,
        errorState,
    ) { state ->
        ManageListsState(
            user = state[0] as User?,
            lists = state[1] as ImmutableList<CustomListMinimal>,
            collaborations = state[2] as ImmutableList<CustomListMinimal>,
            listedIds = state[3] as ImmutableSet<TraktId>,
            toggling = state[4] as ImmutableSet<TraktId>,
            opening = state[5] as TraktId?,
            loading = state[6] as LoadingState,
            error = state[7] as Exception?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
