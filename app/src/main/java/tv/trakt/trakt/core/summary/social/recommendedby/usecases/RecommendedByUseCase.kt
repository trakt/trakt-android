package tv.trakt.trakt.core.summary.social.recommendedby.usecases

import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.model.RecommendedBy
import tv.trakt.trakt.common.networking.api.v3.V3SocialApi

internal class RecommendedByUseCase(
    private val remoteSource: V3SocialApi,
    private val sessionManager: SessionManager,
) {
    suspend fun getRecommendedBy(path: String): RecommendedBy? {
        if (!sessionManager.isAuthenticated()) {
            return null
        }

        return remoteSource
            .getRecommendedBy(path)
            ?.let(RecommendedBy::fromDto)
    }
}
