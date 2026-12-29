package tv.trakt.trakt.core.people.follow.usecases

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.core.featureflags.model.FeatureFlag
import tv.trakt.trakt.core.featureflags.usecases.FeatureFlagsUseCase

internal class ObserveFollowPeopleEnabledUseCase(
    private val featureFlagsUseCase: FeatureFlagsUseCase,
    private val sessionManager: SessionManager,
) {
    fun observeEnabled(): Flow<Boolean> {
        return combine(
            featureFlagsUseCase.observeEnabled(FeatureFlag.FollowCastCrew),
            sessionManager.observeProfile(),
        ) { enabled, user ->
            enabled && user?.isAnyVip == true
        }.distinctUntilChanged()
    }
}
