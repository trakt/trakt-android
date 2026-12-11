package tv.trakt.trakt.core.filters.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.model.MediaGenre
import tv.trakt.trakt.common.model.globalfilter.GlobalFilter
import tv.trakt.trakt.common.model.globalfilter.GlobalFilterMode

private val KEY_FILTERS = stringPreferencesKey("key_global_filters_2")
private val KEY_FILTERS_MODE = stringPreferencesKey("key_global_filters_mode_2")
private val KEY_PARENTAL_GUIDE_EXPANDED = booleanPreferencesKey("key_parental_guide_expanded")
private val KEY_RATINGS_EXPANDED = booleanPreferencesKey("key_ratings_expanded")

internal class DefaultGlobalFilterManager(
    scope: CoroutineScope,
    private val dataStore: DataStore<Preferences>,
    private val analytics: Analytics,
    sessionManager: SessionManager,
) : GlobalFilterManager {
    private val modeState = dataStore.data
        .map { prefs ->
            val value = prefs[KEY_FILTERS_MODE] ?: return@map GlobalFilterMode.Simple
            GlobalFilterMode.entries.find { it.name == value } ?: GlobalFilterMode.Simple
        }
        .stateIn(scope, SharingStarted.Eagerly, GlobalFilterMode.Simple)

    private val parentalGuideExpandedState = dataStore.data
        .map { prefs -> prefs[KEY_PARENTAL_GUIDE_EXPANDED] ?: true }
        .stateIn(scope, SharingStarted.Eagerly, true)

    private val ratingsExpandedState = dataStore.data
        .map { prefs -> prefs[KEY_RATINGS_EXPANDED] ?: false }
        .stateIn(scope, SharingStarted.Eagerly, false)

    private val filtersState = dataStore.data
        .map { prefs ->
            val json = prefs[KEY_FILTERS] ?: return@map GlobalFilter.Default
            Json.decodeFromString(json)
        }
        .stateIn(scope, SharingStarted.Eagerly, GlobalFilter.Default)

    private val filtersShared = filtersState
        .shareIn(scope, SharingStarted.Eagerly, replay = 0)

    init {
        sessionManager.observeProfile()
            .mapNotNull { it?.settings?.likedGenres }
            .distinctUntilChanged()
            .onEach(::refreshFavoriteGenres)
            .launchIn(scope)
    }

    private suspend fun refreshFavoriteGenres(liked: List<MediaGenre>) {
        updateFavoriteGenres { favorites ->
            favorites
                .copy(genres = liked.toImmutableList())
                .takeIf { liked.isNotEmpty() }
        }
    }

    override suspend fun clearFavoriteGenres() {
        updateFavoriteGenres { null }
    }

    private suspend fun updateFavoriteGenres(
        transform: (GlobalFilter.FavoriteGenres) -> GlobalFilter.FavoriteGenres?,
    ) {
        dataStore.edit { prefs ->
            val json = prefs[KEY_FILTERS] ?: return@edit
            val filter = Json.decodeFromString<GlobalFilter>(json)
            val favorites = filter.favoriteGenres ?: return@edit
            val updated = transform(favorites)
            if (updated == favorites) {
                return@edit
            }
            prefs[KEY_FILTERS] = Json.encodeToString(filter.copy(favoriteGenres = updated))
        }
    }

    override suspend fun setFilter(filter: GlobalFilter) {
        val previousMode = filtersState.value.mode
        dataStore.edit { it[KEY_FILTERS] = Json.encodeToString(filter) }

        if (filter.mode != previousMode) {
            analytics.logMediaModeClick(mode = filter.mode.name)
        }
    }

    override suspend fun setMode(mode: GlobalFilterMode) {
        dataStore.edit { it[KEY_FILTERS_MODE] = mode.name }
    }

    override suspend fun setParentalGuideExpanded(expanded: Boolean) {
        dataStore.edit { it[KEY_PARENTAL_GUIDE_EXPANDED] = expanded }
    }

    override suspend fun setRatingsExpanded(expanded: Boolean) {
        dataStore.edit { it[KEY_RATINGS_EXPANDED] = expanded }
    }

    override fun isParentalGuideExpanded(): Boolean = parentalGuideExpandedState.value

    override fun isRatingsExpanded(): Boolean = ratingsExpandedState.value

    override fun getFilter(): GlobalFilter = filtersState.value

    override fun getMode(): GlobalFilterMode = modeState.value

    override fun observeFilter(): Flow<GlobalFilter> = filtersShared
}
