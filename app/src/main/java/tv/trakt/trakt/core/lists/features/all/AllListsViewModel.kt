@file:OptIn(FlowPreview::class)

package tv.trakt.trakt.core.lists.features.all

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.lists.usecases.GetCollaborationsListsUseCase
import tv.trakt.trakt.common.core.lists.usecases.sortSharedLists
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind
import tv.trakt.trakt.common.core.sync.changes.DataChanges
import tv.trakt.trakt.common.data.local.ListsCollaborationsLocalSource
import tv.trakt.trakt.common.data.local.ListsLikedLocalSource
import tv.trakt.trakt.common.data.local.ListsPersonalLocalSource
import tv.trakt.trakt.common.data.local.ListsSmartLocalSource
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.DynamicStringResource
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.ListsItem
import tv.trakt.trakt.common.model.pagination.Pagination
import tv.trakt.trakt.common.model.sorting.ListsSorting
import tv.trakt.trakt.core.lists.ListsConfig
import tv.trakt.trakt.core.lists.features.all.navigation.AllListsDestination
import tv.trakt.trakt.core.lists.sections.liked.usecases.GetLikedListsUseCase
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType.Collaborations
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType.Liked
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType.Personal
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType.Smart
import tv.trakt.trakt.core.lists.sections.personal.usecases.GetPersonalListsUseCase
import tv.trakt.trakt.core.lists.sections.smart.usecases.DeleteSmartListUseCase
import tv.trakt.trakt.core.lists.sections.smart.usecases.GetSmartListsUseCase
import tv.trakt.trakt.resources.R
import kotlin.time.Duration.Companion.milliseconds

internal class AllListsViewModel(
    savedStateHandle: SavedStateHandle,
    private val analytics: Analytics,
    private val getPersonalListsUseCase: GetPersonalListsUseCase,
    private val getLikedListsUseCase: GetLikedListsUseCase,
    private val getCollaborationsListsUseCase: GetCollaborationsListsUseCase,
    private val getSmartListsUseCase: GetSmartListsUseCase,
    private val deleteSmartListUseCase: DeleteSmartListUseCase,
    private val localPersonalListsSource: ListsPersonalLocalSource,
    private val localLikedListsSource: ListsLikedLocalSource,
    private val localCollaborationsListsSource: ListsCollaborationsLocalSource,
    private val localSmartListsSource: ListsSmartLocalSource,
    private val dataChanges: DataChanges,
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val destination = savedStateHandle.toRoute<AllListsDestination>()

    private val initialState = AllListsState()

    private val itemsState = MutableStateFlow(initialState.items)
    private val filterState = MutableStateFlow(destination.initialFilter)
    private val sortingState = MutableStateFlow(initialState.sorting)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val loadingMoreState = MutableStateFlow(initialState.loadingMore)
    private val infoState = MutableStateFlow(initialState.info)
    private val errorState = MutableStateFlow(initialState.error)

    private var page = 1
    private var hasMorePages = false

    private var dataJob: Job? = null
    private var reorderJob: Job? = null

    init {
        loadData()

        observeLists()

        analytics.logScreenView(
            screenName = "all_lists",
        )
    }

    private fun observeLists() {
        merge(
            localPersonalListsSource.observeUpdates(),
            localLikedListsSource.observeUpdates(),
            localCollaborationsListsSource.observeUpdates(),
            localSmartListsSource.observeUpdates(),
        )
            .distinctUntilChanged()
            .debounce(200.milliseconds)
            .onEach { loadData() }
            .launchIn(viewModelScope)

        dataChanges.observe(Kind.Lists)
            .debounce(200.milliseconds)
            .onEach { loadData(reload = true) }
            .launchIn(viewModelScope)
    }

    private fun observeReorder(listIds: List<TraktId>) {
        reorderJob?.cancel()
        val ids = listIds.map { it.value }.toSet()
        reorderJob = dataChanges.observe(Kind.ListOrder)
            .filter { it.targetId in ids }
            .debounce(200.milliseconds)
            .onEach { loadData(reload = true) }
            .launchIn(viewModelScope)
    }

    fun loadData(reload: Boolean = false) {
        dataJob?.cancel()
        dataJob = viewModelScope.launch {
            if (loadEmptyIfNeeded()) {
                return@launch
            }

            try {
                page = 1
                hasMorePages = false

                if (!reload) {
                    val pagination = Pagination(page, ListsConfig.LISTS_ALL_PAGE_LIMIT)
                    val localLists = when (filterState.value) {
                        Smart -> {
                            getSmartListsUseCase.getLocalSmartLists()
                                .sortedByDescending { it.updatedAt }
                                .map(ListsItem::Smart)
                        }
                        Personal -> {
                            getPersonalListsUseCase.getLocalLists(pagination, sortingState.value)
                                .map(ListsItem::Custom)
                        }
                        Collaborations -> {
                            sortSharedLists(
                                lists = getCollaborationsListsUseCase.getLocalLists(),
                                ownerId = sessionManager.getProfile()?.ids?.trakt,
                            )
                                .map(ListsItem::Custom)
                        }
                        Liked -> {
                            getLikedListsUseCase.getLocalLists(pagination)
                                .map(ListsItem::Custom)
                        }
                        else -> {
                            EmptyImmutableList
                        }
                    }.also { items ->
                        itemsState.update {
                            items.toImmutableList()
                        }
                    }

                    if (localLists.isNotEmpty() && (localLists.size < ListsConfig.LISTS_PAGE_LIMIT)) {
                        loadingState.update { Done }
                        hasMorePages = filterState.value != Collaborations &&
                            filterState.value != Smart &&
                            localLists.size >= ListsConfig.LISTS_ALL_PAGE_LIMIT
                        return@launch
                    } else {
                        if (localLists.isEmpty()) {
                            loadingState.update { Loading }
                        } else {
                            loadingState.update { Done }
                            loadingMoreState.update { Loading }
                        }
                    }
                }

                if (reload) {
                    loadingState.update { Loading }
                }

                itemsState.update {
                    val pagination = Pagination(page, ListsConfig.LISTS_ALL_PAGE_LIMIT)
                    when (filterState.value) {
                        Smart -> {
                            getSmartListsUseCase.getSmartLists()
                                .sortedByDescending { it.updatedAt }
                                .map(ListsItem::Smart)
                        }
                        Personal -> {
                            getPersonalListsUseCase.getLists(
                                pagination = pagination,
                                sorting = sortingState.value,
                                notify = reload,
                            )
                                .map(ListsItem::Custom)
                        }
                        Collaborations -> {
                            sortSharedLists(
                                lists = getCollaborationsListsUseCase.getLists(),
                                ownerId = sessionManager.getProfile()?.ids?.trakt,
                            )
                                .map(ListsItem::Custom)
                        }
                        Liked -> {
                            getLikedListsUseCase.getLists(pagination)
                                .map(ListsItem::Custom)
                        }
                        else -> {
                            EmptyImmutableList
                        }
                    }.toImmutableList()
                }

                hasMorePages = filterState.value != Collaborations &&
                    filterState.value != Smart &&
                    (itemsState.value?.size ?: 0) >= ListsConfig.LISTS_ALL_PAGE_LIMIT

                itemsState.value?.map { it.id }?.let {
                    observeReorder(it)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                loadingState.update { Done }
                loadingMoreState.update { Done }
            }
        }
    }

    fun loadMoreData() {
        if (!hasMorePages || loadingMoreState.value.isLoading || loadingState.value.isLoading) {
            return
        }

        dataJob?.cancel()
        dataJob = viewModelScope.launch {
            try {
                page += 1
                loadingMoreState.update { Loading }

                val pagination = Pagination(page, ListsConfig.LISTS_ALL_PAGE_LIMIT)

                val newItems = when (filterState.value) {
                    Personal -> {
                        getPersonalListsUseCase.getLists(
                            pagination = pagination,
                            sorting = sortingState.value,
                        )
                            .map(ListsItem::Custom)
                    }
                    Liked -> {
                        getLikedListsUseCase.getLists(pagination)
                            .map(ListsItem::Custom)
                    }
                    Collaborations, Smart, null -> {
                        EmptyImmutableList
                    }
                }

                if (newItems.isNotEmpty()) {
                    itemsState.update { state ->
                        val lists = state?.plus(newItems)
                        when (filterState.value) {
                            Collaborations -> lists?.sortedByDescending { it.updatedAt }
                            else -> lists
                        }?.toImmutableList()
                    }
                }

                hasMorePages = newItems.size >= ListsConfig.LISTS_ALL_PAGE_LIMIT
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            } finally {
                loadingMoreState.update { Done }
            }
        }
    }

    fun logListShare() {
        analytics.logShare(source = "user-list", type = null)
    }

    fun logMovedListView() {
        analytics.lists.logListCollaborator("view-moved")
    }

    fun deleteSmartList(listId: TraktId) {
        viewModelScope.launch {
            try {
                deleteSmartListUseCase.deleteList(listId)
                analytics.lists.logSmartListDelete()
                infoState.update {
                    DynamicStringResource(R.string.text_info_list_deleted)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    errorState.update { error }
                    Timber.recordError(error)
                }
            }
        }
    }

    fun clearInfo() {
        infoState.update { null }
    }

    private suspend fun loadEmptyIfNeeded(): Boolean {
        if (!sessionManager.isAuthenticated()) {
            itemsState.update { EmptyImmutableList }
            loadingState.update { Done }
            loadingMoreState.update { Done }
            return true
        } else {
            itemsState.update { null }
            loadingState.update { Idle }
            loadingMoreState.update { Idle }
        }

        return false
    }

    fun setFilter(filter: PersonalListType) {
        if (filterState.value == filter) {
            return
        }

        filterState.update { filter }
        itemsState.update { null }

        loadingState.update { Idle }
        loadingMoreState.update { Idle }

        loadData()
    }

    fun setSorting(sorting: ListsSorting) {
        if (sorting == sortingState.value ||
            loadingState.value.isLoading ||
            loadingMoreState.value.isLoading
        ) {
            return
        }

        sortingState.update { sorting }
        loadData()
    }

    override fun onCleared() {
        dataJob?.cancel()
        super.onCleared()
    }

    @Suppress("UNCHECKED_CAST")
    val state = combine(
        itemsState,
        filterState,
        loadingState,
        loadingMoreState,
        sessionManager.observeProfile(),
        errorState,
        infoState,
        sortingState,
    ) { state ->
        AllListsState(
            items = state[0] as ImmutableList<ListsItem>?,
            filter = state[1] as PersonalListType?,
            loading = state[2] as LoadingState,
            loadingMore = state[3] as LoadingState,
            user = state[4] as User?,
            error = state[5] as Exception?,
            info = state[6] as DynamicStringResource?,
            sorting = state[7] as ListsSorting,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
