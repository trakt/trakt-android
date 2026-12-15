package tv.trakt.trakt.core.share.panel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.extensions.toShareUrl
import tv.trakt.trakt.core.share.model.ShareMethod
import tv.trakt.trakt.core.share.model.ShareTarget

internal class SharePanelViewModel(
    private val target: ShareTarget,
    private val sessionManager: SessionManager,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = SharePanelState(target = target)

    private val urlState = MutableStateFlow(initialState.url)

    init {
        analytics.logShareOpen(
            source = target.source,
            type = target.type,
        )
        loadUrl()
    }

    private fun loadUrl() {
        viewModelScope.launch {
            val shareCode = sessionManager.getProfile()?.settings?.shareCode
            urlState.update { target.url.toShareUrl(shareCode) }
        }
    }

    fun onShared(method: ShareMethod?) {
        analytics.logShare(
            source = target.source,
            type = target.type,
            method = method?.value,
        )
    }

    val state = combine(
        urlState,
    ) { state ->
        SharePanelState(
            target = target,
            url = state[0],
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
