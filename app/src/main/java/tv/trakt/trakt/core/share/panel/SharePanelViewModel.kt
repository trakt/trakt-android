package tv.trakt.trakt.core.share.panel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.analytics.experiments.Experiment
import tv.trakt.trakt.common.analytics.experiments.toAnalyticsValue
import tv.trakt.trakt.common.analytics.experiments.usecases.GetExperimentVariantUseCase
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.helpers.extensions.toShareUrl
import tv.trakt.trakt.core.share.model.ShareMethod
import tv.trakt.trakt.core.share.model.ShareTarget

internal class SharePanelViewModel(
    private val target: ShareTarget,
    private val sessionManager: SessionManager,
    private val getExperimentVariantUseCase: GetExperimentVariantUseCase,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = SharePanelState(target = target)

    private val urlState = MutableStateFlow(initialState.url)
    private val experimentState = MutableStateFlow<String?>(null)

    init {
        analytics.logShareOpen(
            source = target.source,
            type = target.type,
        )
        loadUrl()
        loadExperiment()
    }

    private fun loadUrl() {
        viewModelScope.launch {
            val shareCode = sessionManager.getProfile()?.settings?.shareCode
            urlState.update { target.url.toShareUrl(shareCode) }
        }
    }

    private fun loadExperiment() {
        viewModelScope.launch {
            val experiment = Experiment.ShareIcon
            experimentState.update {
                getExperimentVariantUseCase.get(experiment)?.toAnalyticsValue(experiment)
            }
        }
    }

    fun onShared(method: ShareMethod?) {
        analytics.logShare(
            source = target.source,
            type = target.type,
            method = method?.value,
            experiment = experimentState.value,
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
