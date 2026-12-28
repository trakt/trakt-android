package tv.trakt.trakt.ui.components.sorting.sheets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.core.billing.analytics.VipUpsellImpressions
import tv.trakt.trakt.core.billing.model.VipUpsellSource

internal class ForYouSortViewModel(
    private val sessionManager: SessionManager,
    private val upsellImpressions: VipUpsellImpressions,
) : ViewModel() {
    private val initialState = ForYouSortState()

    private val userState = MutableStateFlow(initialState.user)

    init {
        observeUser()
    }

    private fun observeUser() {
        sessionManager.observeProfile()
            .onEach { user -> userState.update { user } }
            .launchIn(viewModelScope)
    }

    fun logUpsellSeen() {
        upsellImpressions.log(VipUpsellSource.ForYouSort)
    }

    val state = combine(userState) { state ->
        ForYouSortState(
            user = state[0],
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
