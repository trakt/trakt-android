package tv.trakt.trakt.core.offline.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import tv.trakt.trakt.common.model.MediaType
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.offline.model.OfflineAction
import java.io.File

class OfflineActionsLocalSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun createSource(file: File = File(folder.root, "offline.preferences_pb")): OfflineActionsLocalSource {
        return OfflineActionsLocalSource(
            dataStore = PreferenceDataStoreFactory.create(produceFile = { file }),
        )
    }

    private suspend fun OfflineActionsLocalSource.drain(): List<OfflineAction> {
        val queued = first() ?: return emptyList()
        remove(queued.id)
        return listOf(queued.action) + drain()
    }

    @Test
    fun `keeps every action type in the order it was queued`() =
        runTest {
            val actions = listOf(
                OfflineAction.RemoveMovieFromWatchlist(TraktId(1)),
                OfflineAction.RemoveShowFromFavorites(TraktId(2)),
                OfflineAction.PostRating(MediaType.Episode, TraktId(3), rating = 8),
                OfflineAction.AddMovieToHistory(TraktId(4), watchedAt = "2026-12-10T10:00:00Z"),
                OfflineAction.RemoveMoviePlay(TraktId(4), playId = 99L),
                OfflineAction.AddShowToHistory(TraktId(5), watchedAt = "released", watchAgain = true),
                OfflineAction.AddShowEpisodeToHistory(TraktId(5), season = 1, episode = 2, watchedAt = "unknown"),
                OfflineAction.AddEpisodesToHistory(listOf(TraktId(6), TraktId(7)), watchedAt = "2026-12-10T10:00:00Z"),
                OfflineAction.AddDatedEpisodesToHistory(listOf(TraktId(8) to "2026-12-01T10:00:00Z")),
                OfflineAction.RemoveSeasonFromHistory(TraktId(9)),
            )
            val source = createSource()

            actions.forEach { source.add(it) }

            assertEquals(actions, source.drain())
        }

    @Test
    fun `latest action for the same media replaces the queued one`() =
        runTest {
            val source = createSource()

            source.add(OfflineAction.AddMovieToHistory(TraktId(1), watchedAt = "2026-12-10T10:00:00Z"))
            source.add(OfflineAction.RemoveMovieFromWatchlist(TraktId(1)))
            source.add(OfflineAction.PostRating(MediaType.Movie, TraktId(1), rating = 7))
            source.add(OfflineAction.RemoveMovieFromHistory(TraktId(1)))
            source.add(OfflineAction.PostRating(MediaType.Movie, TraktId(1), rating = 0))

            assertEquals(
                listOf(
                    OfflineAction.RemoveMovieFromWatchlist(TraktId(1)),
                    OfflineAction.RemoveMovieFromHistory(TraktId(1)),
                    OfflineAction.PostRating(MediaType.Movie, TraktId(1), rating = 0),
                ),
                source.drain(),
            )
        }

    @Test
    fun `removing a single play does not replace an action for the whole title`() =
        runTest {
            val source = createSource()

            source.add(OfflineAction.AddMovieToHistory(TraktId(1), watchedAt = "2026-12-10T10:00:00Z"))
            source.add(OfflineAction.RemoveMoviePlay(TraktId(1), playId = 99L))

            assertEquals(2, source.drain().size)
        }

    @Test
    fun `unreported failures are returned once`() =
        runTest {
            val source = createSource()

            source.addUnreportedFailures(2)
            source.addUnreportedFailures(1)

            assertEquals(3, source.takeUnreportedFailures())
            assertEquals(0, source.takeUnreportedFailures())
        }

    @Test
    fun `clear drops queued actions`() =
        runTest {
            val source = createSource()
            source.add(OfflineAction.RemoveShowFromWatchlist(TraktId(1)))

            source.clear()

            assertNull(source.first())
        }
}
