package tv.trakt.trakt.ui.components.backdropimage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.auth.session.SessionManager

@Suppress("UNCHECKED_CAST", "USELESS_CAST")
internal class BackdropImageViewModel(
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val initialState = BackdropImageState()

    private val userImageUrlState = MutableStateFlow(initialState.userImageUrl)

    fun loadUserImage() {
        viewModelScope.launch {
            val userImageUrl = sessionManager.getProfileImage().orEmpty()
            userImageUrlState.update { userImageUrl }
        }
    }

    val state = combine(
        userImageUrlState,
    ) { state ->
        BackdropImageState(
            userImageUrl = state[0] as String?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
