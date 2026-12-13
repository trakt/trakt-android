package tv.trakt.trakt.core.lists.features.smart

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import timber.log.Timber
import tv.trakt.trakt.common.core.streamings.model.StreamingServiceOptions
import tv.trakt.trakt.common.core.streamings.usecase.GetStreamingServiceOptionsUseCase
import tv.trakt.trakt.common.core.user.CollectionStateProvider
import tv.trakt.trakt.common.core.user.UserCollectionState
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.errors.GlobalErrorsManager
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter.Certification
import tv.trakt.trakt.common.model.globalfilter.GlobalFilterMode
import tv.trakt.trakt.common.model.lists.AwardCeremony
import tv.trakt.trakt.common.model.lists.SmartList
import tv.trakt.trakt.common.model.lists.SmartListFilters
import tv.trakt.trakt.common.model.lists.SmartListLanguage
import tv.trakt.trakt.common.model.lists.toApiParams
import tv.trakt.trakt.core.lists.features.smart.navigation.CreateSmartListDestination
import tv.trakt.trakt.core.lists.features.smart.usecase.CreateSmartListUseCase
import tv.trakt.trakt.core.lists.features.smart.usecase.GetSmartListFilterOptionsUseCase
import tv.trakt.trakt.core.lists.features.smart.usecase.GetSmartListPreviewUseCase
import tv.trakt.trakt.core.lists.features.smart.usecase.UpdateSmartListUseCase
import tv.trakt.trakt.core.lists.model.SmartListItem

@Suppress("UNCHECKED_CAST")
internal class CreateSmartListViewModel(
    savedStateHandle: SavedStateHandle,
    private val getSmartListPreviewUseCase: GetSmartListPreviewUseCase,
    private val getSmartListFilterOptionsUseCase: GetSmartListFilterOptionsUseCase,
    private val createSmartListUseCase: CreateSmartListUseCase,
    private val updateSmartListUseCase: UpdateSmartListUseCase,
    private val collectionStateProvider: CollectionStateProvider,
    private val getStreamingServiceOptionsUseCase: GetStreamingServiceOptionsUseCase,
    private val errorsManager: GlobalErrorsManager,
    private val analytics: Analytics,
) : ViewModel() {
    private val destination = savedStateHandle.toRoute<CreateSmartListDestination>()
    private val editList = destination.listJson?.let { Json.decodeFromString<SmartList>(it) }
    private val initialFilters = editList?.filters?.withGroupedCertifications()
        ?: destination.filtersJson?.let { Json.decodeFromString<SmartListFilters>(it) }
        ?: SmartListFilters.Default
    private val initialName = editList?.name ?: destination.name.orEmpty()

    private val initialState = CreateSmartListState(
        editList = editList,
        initialName = initialName,
        initialFilters = initialFilters,
        filters = initialFilters,
    )

    private val itemsState = MutableStateFlow(initialState.items)
    private val filtersState = MutableStateFlow(initialState.filters)
    private val creatingState = MutableStateFlow(initialState.creating)
    private val loadingState = MutableStateFlow(initialState.loading)
    private val errorState = MutableStateFlow(initialState.error)
    private val successState = MutableStateFlow(initialState.success)
    private val awardCatalogState = MutableStateFlow(initialState.awardCatalog)
    private val languagesState = MutableStateFlow(initialState.languages)
    private val streamingOptionsState = MutableStateFlow(initialState.streamingOptions)

    private var dataJob: Job? = null
    private var languagesJob: Job? = null
    private var streamingOptionsJob: Job? = null
    private val awardCatalogJob = loadAwardCatalog()

    init {
        loadData()
        loadLanguages()
        observeCollection()
        observeStreamingCountry()
    }

    private fun observeStreamingCountry() {
        filtersState
            .map { it.watchnowCountry }
            .distinctUntilChanged()
            .onEach(::loadStreamingOptions)
            .launchIn(viewModelScope)
    }

    private fun loadStreamingOptions(countryCode: String?) {
        streamingOptionsJob?.cancel()
        streamingOptionsJob = viewModelScope.launch {
            try {
                streamingOptionsState.update { getStreamingServiceOptionsUseCase.getOptions(countryCode) }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadAwardCatalog(): Job {
        return viewModelScope.launch {
            try {
                awardCatalogState.update { getSmartListFilterOptionsUseCase.getAwardCatalog() }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private fun loadLanguages() {
        languagesJob?.cancel()
        languagesJob = viewModelScope.launch {
            try {
                languagesState.update {
                    getSmartListFilterOptionsUseCase.getLanguages(filtersState.value.media)
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            }
        }
    }

    private suspend fun typedFilters(): SmartListFilters {
        awardCatalogJob.join()
        return filtersState.value.withAwardsFor(awardCatalogState.value)
    }

    private fun observeCollection() {
        collectionStateProvider.launchIn(viewModelScope)
    }

    fun loadData() {
        dataJob?.cancel()
        dataJob = viewModelScope.launch {
            loadingState.update { Loading }
            errorState.update { null }

            try {
                itemsState.update {
                    getSmartListPreviewUseCase.getPreviewItems(typedFilters())
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                    errorState.update { error }
                }
            } finally {
                loadingState.update { Idle }
                dataJob = null
            }
        }
    }

    fun saveList(name: String) {
        if (creatingState.value.isLoading) {
            return
        }

        viewModelScope.launch {
            creatingState.update { Loading }
            errorState.update { null }

            try {
                when (editList) {
                    null -> createList(name)
                    else -> updateList(editList, name)
                }
                successState.update { true }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    creatingState.update { Idle }
                    if (!errorsManager.tryEmitVipLimit(error)) {
                        Timber.recordError(error)
                        errorState.update { error }
                    }
                }
            }
        }
    }

    private suspend fun createList(name: String) {
        createSmartListUseCase.createList(
            name = name,
            filters = typedFilters(),
        )
        analytics.lists.logSmartListCreate()
    }

    private suspend fun updateList(
        list: SmartList,
        name: String,
    ) {
        updateSmartListUseCase.updateList(
            listId = list.ids.trakt,
            name = name,
            filters = typedFilters(),
        )
        analytics.lists.logSmartListUpdate()
    }

    fun setFilters(newFilters: SmartListFilters) {
        if (newFilters == filtersState.value) {
            return
        }
        val mediaChanged = newFilters.media != filtersState.value.media
        logFilterChanges(previous = filtersState.value, current = newFilters)
        filtersState.update { newFilters }
        loadData()

        if (mediaChanged) {
            loadLanguages()
        }
    }

    private fun logFilterChanges(
        previous: SmartListFilters,
        current: SmartListFilters,
    ) {
        val previousParams = previous.toApiParams()
        val currentParams = current.toApiParams()

        (previousParams.keys + currentParams.keys)
            .filter { it !in UNTRACKED_PARAMS && previousParams[it] != currentParams[it] }
            .forEach { key ->
                analytics.logFilter(
                    id = key,
                    set = key in currentParams,
                    mode = GlobalFilterMode.Advanced.name,
                )
            }
    }

    fun clearError() {
        errorState.update { null }
    }

    val state = combine(
        itemsState,
        filtersState,
        creatingState,
        loadingState,
        errorState,
        successState,
        collectionStateProvider.stateFlow,
        awardCatalogState,
        languagesState,
        streamingOptionsState,
    ) { state ->
        CreateSmartListState(
            editList = editList,
            initialName = initialName,
            initialFilters = initialFilters,
            items = state[0] as? ImmutableList<SmartListItem>,
            filters = state[1] as SmartListFilters,
            creating = state[2] as LoadingState,
            loading = state[3] as LoadingState,
            error = state[4] as? Exception,
            success = state[5] as Boolean,
            collection = state[6] as UserCollectionState,
            awardCatalog = state[7] as ImmutableList<AwardCeremony>,
            languages = state[8] as ImmutableList<SmartListLanguage>,
            streamingOptions = state[9] as StreamingServiceOptions,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}

private val UNTRACKED_PARAMS = setOf("source", "media_type")

// The API stores certification groups as separate tokens, while the editor selects whole groups.
private fun SmartListFilters.withGroupedCertifications(): SmartListFilters {
    return copy(
        certifications = certifications?.toCertificationGroups(),
        excludedCertifications = excludedCertifications?.toCertificationGroups(),
    )
}

private fun List<String>.toCertificationGroups(): ImmutableList<String> {
    val groups = Certification.entries.filter { group ->
        group.slug.split(',').all { it in this }
    }
    val groupedTokens = groups.flatMap { it.slug.split(',') }.toSet()

    return (groups.map { it.slug } + filterNot { it in groupedTokens })
        .distinct()
        .toImmutableList()
}
