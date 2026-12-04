package tv.trakt.trakt.common.data.local

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tv.trakt.trakt.common.model.Season
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.recap.SeasonRecap
import tv.trakt.trakt.common.model.recap.ShowRecapStory

class RecapLocalSource {
    private val mutex = Mutex()
    private val recaps = mutableMapOf<Key, SeasonRecap>()
    private val stories = mutableMapOf<Key, ShowRecapStory>()
    private val seasons = mutableMapOf<TraktId, List<Season>>()

    suspend fun getSeasons(showId: TraktId): List<Season>? {
        return mutex.withLock {
            seasons[showId]
        }
    }

    suspend fun upsertSeasons(
        showId: TraktId,
        seasons: List<Season>,
    ) {
        mutex.withLock {
            this.seasons[showId] = seasons
        }
    }

    suspend fun getRecap(key: Key): SeasonRecap? {
        return mutex.withLock {
            recaps[key]
        }
    }

    suspend fun upsertRecap(
        key: Key,
        recap: SeasonRecap,
    ) {
        mutex.withLock {
            recaps[key] = recap
        }
    }

    suspend fun getStory(key: Key): ShowRecapStory? {
        return mutex.withLock {
            stories[key]
        }
    }

    suspend fun upsertStory(
        key: Key,
        story: ShowRecapStory,
    ) {
        mutex.withLock {
            stories[key] = story
        }
    }

    // Recaps can differ for VIP users, so each tier is cached separately.
    data class Key(
        val showId: TraktId,
        val season: Int,
        val isVip: Boolean,
    )
}
