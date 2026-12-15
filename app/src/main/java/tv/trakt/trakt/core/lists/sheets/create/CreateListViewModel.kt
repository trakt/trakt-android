package tv.trakt.trakt.core.lists.sheets.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.data.local.UserListsLocalSource
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_TRAKT_VIP_LIMIT
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.lists.CustomList.Privacy.Private
import tv.trakt.trakt.common.model.lists.CustomList.Privacy.Public
import tv.trakt.trakt.core.lists.sheets.create.usecases.CreateListUseCase
import tv.trakt.trakt.core.user.usecases.social.LoadUserSocialUseCase

@Suppress("UNCHECKED_CAST")
internal class CreateListViewModel(
    private val createListUseCase: CreateListUseCase,
    private val loadSocialUseCase: LoadUserSocialUseCase,
    private val userListsLocalSource: UserListsLocalSource,
    private val sessionManager: SessionManager,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = CreateListState()

    private val loadingState = MutableStateFlow(initialState.loading)
    private val errorState = MutableStateFlow(initialState.error)
    private val limitErrorState = MutableStateFlow(initialState.listsLimitError)
    private val initialPrivacyState = MutableStateFlow(initialState.initialPrivacy)
    private val collaboratorsOfferState = MutableStateFlow(initialState.collaboratorsOffer)

    private val hasFollowers: Deferred<Boolean>

    init {
        loadData()
        hasFollowers = loadFollowers()
    }

    private fun loadData() {
        viewModelScope.launch {
            val isPrivate = sessionManager.getProfile()?.isPrivate ?: return@launch
            initialPrivacyState.update {
                if (isPrivate) Private else Public
            }
        }
    }

    private fun loadFollowers(): Deferred<Boolean> {
        return viewModelScope.async {
            try {
                loadSocialUseCase.loadFollowers().isNotEmpty()
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.w(error, "Failed to load followers")
                }
                false
            }
        }
    }

    fun createList(
        name: String,
        description: String?,
        privacy: CustomList.Privacy,
    ) {
        if (loadingState.value.isLoading) {
            return
        }

        viewModelScope.launch {
            try {
                loadingState.update { Loading }
                val list = createListUseCase.createList(
                    name = name,
                    description = description,
                    privacy = privacy,
                )
                analytics.lists.logListCreate()

                // Clear cached lists to force refresh next time lists are accessed.
                userListsLocalSource.clear()

                if (hasFollowers.await()) {
                    collaboratorsOfferState.update { list }
                    analytics.lists.logListCollaborator(ACTION_OFFER)
                }

                loadingState.update { Done }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (error.getHttpCode() == HTTP_ERROR_TRAKT_VIP_LIMIT) {
                        limitErrorState.update { error }
                    } else {
                        errorState.update { error }
                    }
                }
                loadingState.update { Idle }
            }
        }
    }

    fun logCollaboratorsOfferOpen() {
        analytics.lists.logListCollaborator(ACTION_OFFER_OPEN)
    }

    val state = combine(
        loadingState,
        errorState,
        limitErrorState,
        initialPrivacyState,
        collaboratorsOfferState,
    ) { state ->
        CreateListState(
            loading = state[0] as LoadingState,
            error = state[1] as Exception?,
            listsLimitError = state[2] as Exception?,
            initialPrivacy = state[3] as CustomList.Privacy,
            collaboratorsOffer = state[4] as CustomList?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )

    private companion object {
        const val ACTION_OFFER = "offer"
        const val ACTION_OFFER_OPEN = "offer-open"
    }
}
