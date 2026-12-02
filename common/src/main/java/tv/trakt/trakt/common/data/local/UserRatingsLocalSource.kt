package tv.trakt.trakt.common.data.local

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.ratings.UserRating
import java.time.Instant

class UserRatingsLocalSource {
    private val mutex = Mutex()

    private var showsStorage: MutableMap<TraktId, UserRating>? = null
    private var moviesStorage: MutableMap<TraktId, UserRating>? = null
    private var episodesStorage: MutableMap<TraktId, UserRating>? = null
    private var seasonsStorage: MutableMap<TraktId, UserRating>? = null

    private val updatedAt = MutableSharedFlow<Instant?>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    suspend fun setMovies(
        movies: List<UserRating>,
        notify: Boolean = false,
    ) {
        mutex.withLock {
            if (moviesStorage == null) {
                moviesStorage = mutableMapOf()
            }
            moviesStorage?.let { storage ->
                storage.clear()
                storage.putAll(movies.associateBy { it.mediaId })
            }

            if (notify) {
                updatedAt.tryEmit(nowUtcInstant())
            }
        }
    }

    suspend fun setShows(
        shows: List<UserRating>,
        notify: Boolean = false,
    ) {
        mutex.withLock {
            if (showsStorage == null) {
                showsStorage = mutableMapOf()
            }

            showsStorage?.let { storage ->
                storage.clear()
                storage.putAll(shows.associateBy { it.mediaId })
            }

            if (notify) {
                updatedAt.tryEmit(nowUtcInstant())
            }
        }
    }

    suspend fun setEpisodes(
        episodes: List<UserRating>,
        notify: Boolean = false,
    ) {
        mutex.withLock {
            if (episodesStorage == null) {
                episodesStorage = mutableMapOf()
            }

            episodesStorage?.let { storage ->
                storage.clear()
                storage.putAll(episodes.associateBy { it.mediaId })
            }

            if (notify) {
                updatedAt.tryEmit(nowUtcInstant())
            }
        }
    }

    suspend fun setSeasons(
        seasons: List<UserRating>,
        notify: Boolean = false,
    ) {
        mutex.withLock {
            if (seasonsStorage == null) {
                seasonsStorage = mutableMapOf()
            }

            seasonsStorage?.let { storage ->
                storage.clear()
                storage.putAll(seasons.associateBy { it.mediaId })
            }

            if (notify) {
                updatedAt.tryEmit(nowUtcInstant())
            }
        }
    }

    fun observeUpdates(): Flow<Instant?> {
        return updatedAt.asSharedFlow()
    }

    suspend fun containsShow(id: TraktId): Boolean {
        return mutex.withLock {
            showsStorage?.containsKey(id) == true
        }
    }

    suspend fun containsMovie(id: TraktId): Boolean {
        return mutex.withLock {
            moviesStorage?.containsKey(id) == true
        }
    }

    suspend fun containsEpisode(id: TraktId): Boolean {
        return mutex.withLock {
            episodesStorage?.containsKey(id) == true
        }
    }

    suspend fun containsSeason(id: TraktId): Boolean {
        return mutex.withLock {
            seasonsStorage?.containsKey(id) == true
        }
    }

    suspend fun isMoviesLoaded(): Boolean {
        return mutex.withLock {
            moviesStorage != null
        }
    }

    suspend fun isShowsLoaded(): Boolean {
        return mutex.withLock {
            showsStorage != null
        }
    }

    suspend fun isEpisodesLoaded(): Boolean {
        return mutex.withLock {
            episodesStorage != null
        }
    }

    suspend fun isSeasonsLoaded(): Boolean {
        return mutex.withLock {
            seasonsStorage != null
        }
    }

    suspend fun getAll(): List<UserRating> {
        return mutex.withLock {
            val movies = moviesStorage?.values ?: emptyList()
            val shows = showsStorage?.values ?: emptyList()
            val episodes = episodesStorage?.values ?: emptyList()
            val seasons = seasonsStorage?.values ?: emptyList()
            (movies + shows + episodes + seasons)
        }
    }

    suspend fun getShows(): List<UserRating> {
        return mutex.withLock {
            showsStorage?.values?.toList() ?: emptyList()
        }
    }

    suspend fun getMovies(): List<UserRating> {
        return mutex.withLock {
            moviesStorage?.values?.toList() ?: emptyList()
        }
    }

    suspend fun getEpisodes(): List<UserRating> {
        return mutex.withLock {
            episodesStorage?.values?.toList() ?: emptyList()
        }
    }

    suspend fun getSeasons(): List<UserRating> {
        return mutex.withLock {
            seasonsStorage?.values?.toList() ?: emptyList()
        }
    }

    suspend fun removeMovies(
        ids: Set<TraktId>,
        notify: Boolean = false,
    ) {
        mutex.withLock {
            moviesStorage?.let { storage ->
                ids.forEach { id ->
                    storage.remove(id)
                }
            }

            if (notify) {
                updatedAt.tryEmit(nowUtcInstant())
            }
        }
    }

    suspend fun removeShows(
        ids: Set<TraktId>,
        notify: Boolean = false,
    ) {
        mutex.withLock {
            showsStorage?.let { storage ->
                ids.forEach { id ->
                    storage.remove(id)
                }
            }

            if (notify) {
                updatedAt.tryEmit(nowUtcInstant())
            }
        }
    }

    suspend fun removeEpisodes(
        ids: Set<TraktId>,
        notify: Boolean = false,
    ) {
        mutex.withLock {
            episodesStorage?.let { storage ->
                ids.forEach { id ->
                    storage.remove(id)
                }
            }

            if (notify) {
                updatedAt.tryEmit(nowUtcInstant())
            }
        }
    }

    suspend fun removeSeasons(
        ids: Set<TraktId>,
        notify: Boolean = false,
    ) {
        mutex.withLock {
            seasonsStorage?.let { storage ->
                ids.forEach { id ->
                    storage.remove(id)
                }
            }

            if (notify) {
                updatedAt.tryEmit(nowUtcInstant())
            }
        }
    }

    fun clear() {
        moviesStorage?.clear()
        showsStorage?.clear()
        episodesStorage?.clear()
        seasonsStorage?.clear()

        moviesStorage = null
        showsStorage = null
        episodesStorage = null
        seasonsStorage = null

        updatedAt.tryEmit(null)
    }
}
