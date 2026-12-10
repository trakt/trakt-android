package tv.trakt.trakt.core.offline.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import timber.log.Timber
import tv.trakt.trakt.core.offline.model.OfflineAction
import tv.trakt.trakt.core.offline.model.OfflineActionType
import tv.trakt.trakt.core.offline.model.QueuedOfflineAction
import java.util.UUID

private val json = Json { ignoreUnknownKeys = true }

private val KEY_ACTIONS = stringPreferencesKey("key_offline_actions")
private val KEY_UNREPORTED_FAILURES = intPreferencesKey("key_offline_unreported_failures")

internal class OfflineActionsLocalSource(
    private val dataStore: DataStore<Preferences>,
) {
    suspend fun add(action: OfflineAction) {
        dataStore.edit { preferences ->
            val queued = QueuedOfflineAction(
                id = UUID.randomUUID().toString(),
                action = action,
            )
            val actions = preferences.readActions()
                .filterNot { it.action.replacedInQueueBy(action) }
                .plus(queued)
            preferences[KEY_ACTIONS] = json.encodeToString(actions)
        }
    }

    suspend fun removeReplacedBy(action: OfflineAction) {
        if (dataStore.data.first().readActions().none { it.action.outdatedBy(action) }) {
            return
        }
        dataStore.edit { preferences ->
            val actions = preferences.readActions().filterNot { it.action.outdatedBy(action) }
            preferences[KEY_ACTIONS] = json.encodeToString(actions)
        }
    }

    suspend fun first(): QueuedOfflineAction? {
        return dataStore.data.first().readActions().firstOrNull()
    }

    suspend fun remove(id: String) {
        dataStore.edit { preferences ->
            val actions = preferences.readActions().filterNot { it.id == id }
            preferences[KEY_ACTIONS] = json.encodeToString(actions)
        }
    }

    suspend fun addServerError(id: String) {
        dataStore.edit { preferences ->
            val actions = preferences.readActions().map { queued ->
                if (queued.id == id) queued.copy(serverErrors = queued.serverErrors + 1) else queued
            }
            preferences[KEY_ACTIONS] = json.encodeToString(actions)
        }
    }

    suspend fun addUnreportedFailures(count: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_UNREPORTED_FAILURES] = (preferences[KEY_UNREPORTED_FAILURES] ?: 0) + count
        }
    }

    suspend fun takeUnreportedFailures(): Int {
        if ((dataStore.data.first()[KEY_UNREPORTED_FAILURES] ?: 0) == 0) {
            return 0
        }
        var count = 0
        dataStore.edit { preferences ->
            count = preferences[KEY_UNREPORTED_FAILURES] ?: 0
            preferences.remove(KEY_UNREPORTED_FAILURES)
        }
        return count
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private fun Preferences.readActions(): List<QueuedOfflineAction> {
        val encoded = this[KEY_ACTIONS] ?: return emptyList()
        return try {
            json.decodeFromString<List<QueuedOfflineAction>>(encoded)
        } catch (error: SerializationException) {
            // A stored action no longer matches the model after an app update and cannot be replayed.
            Timber.w(error, "Dropping unreadable offline actions")
            emptyList()
        }
    }

    private fun OfflineAction.hasSameTargetAs(other: OfflineAction): Boolean {
        return type.domain == other.type.domain && mediaKey == other.mediaKey
    }

    // A play is additive: queued after a removal or another play, it must not cancel them.
    private fun OfflineAction.replacedInQueueBy(incoming: OfflineAction): Boolean {
        if (!hasSameTargetAs(incoming)) {
            return false
        }
        return incoming.type != OfflineActionType.HistoryAdd || this == incoming
    }

    // A removal replayed after a play that was already sent would delete that play.
    private fun OfflineAction.outdatedBy(sent: OfflineAction): Boolean {
        if (!hasSameTargetAs(sent)) {
            return false
        }
        val isAnotherPlay = type == OfflineActionType.HistoryAdd &&
            sent.type == OfflineActionType.HistoryAdd &&
            this != sent
        return !isAnotherPlay
    }
}
