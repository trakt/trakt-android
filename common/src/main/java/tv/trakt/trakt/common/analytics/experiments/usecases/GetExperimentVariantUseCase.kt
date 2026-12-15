package tv.trakt.trakt.common.analytics.experiments.usecases

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import tv.trakt.trakt.common.analytics.experiments.Experiment
import tv.trakt.trakt.common.analytics.experiments.ExperimentVariant
import tv.trakt.trakt.common.analytics.experiments.toExperimentVariant
import tv.trakt.trakt.common.auth.session.SessionManager

class GetExperimentVariantUseCase(
    private val sessionManager: SessionManager,
) {
    fun observe(experiment: Experiment): Flow<ExperimentVariant?> {
        return sessionManager.observeProfile()
            .map { profile -> profile?.let { toExperimentVariant(experiment, it.ids.trakt) } }
            .distinctUntilChanged()
    }

    suspend fun get(experiment: Experiment): ExperimentVariant? {
        val profile = sessionManager.getProfile() ?: return null
        return toExperimentVariant(experiment, profile.ids.trakt)
    }
}
