package tv.trakt.trakt.core.gettingstarted.domain

import kotlinx.coroutines.flow.Flow
import tv.trakt.trakt.common.data.local.GettingStartedLocalSource
import tv.trakt.trakt.common.model.GettingStartedRecord
import tv.trakt.trakt.common.model.TraktId

internal class GettingStartedRecordUseCase(
    private val localSource: GettingStartedLocalSource,
) {
    fun observeRecord(userId: TraktId): Flow<GettingStartedRecord?> {
        return localSource.observeRecord(userId)
    }

    suspend fun updateRecord(
        userId: TraktId,
        transform: (GettingStartedRecord?) -> GettingStartedRecord?,
    ) {
        localSource.update(userId, transform)
    }
}
