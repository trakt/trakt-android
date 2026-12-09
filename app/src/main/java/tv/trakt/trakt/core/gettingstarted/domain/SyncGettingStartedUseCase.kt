package tv.trakt.trakt.core.gettingstarted.domain

import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import timber.log.Timber
import tv.trakt.trakt.common.data.local.GettingStartedLocalSource
import tv.trakt.trakt.common.data.remote.ClientStateRemoteSource
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.GettingStartedRecord
import tv.trakt.trakt.common.model.GettingStartedRecord.Companion.CLIENT_STATE_KEY
import tv.trakt.trakt.common.model.GettingStartedRecord.Companion.CLIENT_STATE_SET_ID
import tv.trakt.trakt.common.model.TraktId
import kotlin.time.Duration.Companion.seconds

private val pullTimeout = 3.seconds

internal sealed interface GettingStartedRemote {
    data object Unavailable : GettingStartedRemote

    data object Unreadable : GettingStartedRemote

    data class Loaded(
        val record: GettingStartedRecord?,
    ) : GettingStartedRemote
}

internal class SyncGettingStartedUseCase(
    private val remoteSource: ClientStateRemoteSource,
    private val localSource: GettingStartedLocalSource,
) {
    suspend fun pull(userId: TraktId): GettingStartedRemote {
        val clientState = withTimeoutOrNull(pullTimeout) { fetchClientState() }
            ?: return GettingStartedRemote.Unavailable
        val remote = parseRemote(clientState)
        if (remote is GettingStartedRemote.Loaded) {
            localSource.update(userId) { local -> mergeGettingStarted(local, remote.record) }
        }
        return remote
    }

    suspend fun push(record: GettingStartedRecord): Boolean {
        return try {
            remoteSource.patchClientState(
                key = CLIENT_STATE_KEY,
                value = JsonObject(mapOf(CLIENT_STATE_SET_ID to record.toDto())),
            )
            true
        } catch (error: Exception) {
            error.rethrowCancellation { Timber.w(error) }
            false
        }
    }

    private suspend fun fetchClientState(): JsonObject? {
        return try {
            remoteSource.getClientState()
        } catch (error: Exception) {
            error.rethrowCancellation { Timber.w(error) }
            null
        }
    }

    private fun parseRemote(clientState: JsonObject): GettingStartedRemote {
        val sets = clientState[CLIENT_STATE_KEY] ?: return GettingStartedRemote.Loaded(null)
        if (sets !is JsonObject) return GettingStartedRemote.Unreadable
        val set = sets[CLIENT_STATE_SET_ID] ?: return GettingStartedRemote.Loaded(null)
        return GettingStartedRecord.fromDto(set)
            ?.let(GettingStartedRemote::Loaded)
            ?: GettingStartedRemote.Unreadable
    }
}
