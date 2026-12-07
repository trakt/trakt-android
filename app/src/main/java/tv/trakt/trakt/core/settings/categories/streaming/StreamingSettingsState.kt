package tv.trakt.trakt.core.settings.categories.streaming

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.Config
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.streamings.StreamingSource

@Immutable
internal data class StreamingSettingsState(
    val user: User? = null,
    val sources: ImmutableMap<String, ImmutableList<StreamingSource>>? = null,
    val sourcesFailed: Boolean = false,
    val loading: LoadingState = LoadingState.Idle,
) {
    val country: String
        get() = user?.streamings?.country ?: Config.DEFAULT_COUNTRY_CODE

    val countrySources: ImmutableList<StreamingSource>
        get() = sources?.get(country) ?: persistentListOf()

    val favoriteSlugs: Set<String>
        get() {
            val prefix = "$country-"
            return user?.streamings?.favorites.orEmpty()
                .filter { it.startsWith(prefix) }
                .map { it.removePrefix(prefix) }
                .toSet()
        }

    val favoriteSources: List<StreamingSource>
        get() = favoriteSlugs.let { slugs -> countrySources.filter { it.source in slugs } }
}
