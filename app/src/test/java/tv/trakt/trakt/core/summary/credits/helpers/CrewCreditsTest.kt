package tv.trakt.trakt.core.summary.credits.helpers

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.trakt.trakt.common.networking.CrewMemberDto
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole

class CrewCreditsTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun member(
        id: Int,
        name: String,
        vararg jobs: String,
        episodes: Int? = null,
    ): CrewMemberDto =
        json.decodeFromString(
            """
            {
              "person": {"name": "$name", "ids": {"trakt": $id, "slug": "person-$id", "imdb": null, "tmdb": null}},
              "job": "${jobs.first()}",
              "jobs": [${jobs.joinToString { "\"$it\"" }}],
              "episode_count": $episodes
            }
            """.trimIndent(),
        )

    @Test
    fun `lists creators, directors, writers, then the rest of the directing department`() {
        val credits = mapOf(
            "directing" to listOf(
                member(1, "Assistant", "First Assistant Director"),
                member(2, "Director", "Director"),
            ),
            "writing" to listOf(member(3, "Writer", "Writer")),
            "created by" to listOf(member(4, "Creator", "Creator")),
            "production" to listOf(member(5, "Producer", "Producer")),
        ).toCrewCredits(limit = 10)

        assertEquals(
            listOf("Creator", "Director", "Writer", "Assistant"),
            credits.map { it.crew.person.name },
        )
    }

    @Test
    fun `lists someone in several departments once, for the first, with every job`() {
        val credits = mapOf(
            "created by" to listOf(member(1, "Taran", "Creator", episodes = 2)),
            "directing" to listOf(member(1, "Taran", "Director", episodes = 6)),
        ).toCrewCredits(limit = 10)

        val credit = credits.single()
        assertEquals(PersonCreditsRole.CreatedBy, credit.firstRole)
        assertEquals(listOf("Creator", "Director"), credit.crew.jobs.toList())
        assertEquals(6, credit.crew.episodesCount)
    }

    @Test
    fun `keeps the first people up to the limit`() {
        val credits = mapOf(
            "writing" to listOf(member(1, "First", "Writer"), member(2, "Second", "Writer")),
        ).toCrewCredits(limit = 1)

        assertEquals(listOf("First"), credits.map { it.crew.person.name })
    }

    @Test
    fun `is empty without creators, directors or writers`() {
        val credits = mapOf(
            "production" to listOf(member(1, "Producer", "Producer")),
        ).toCrewCredits(limit = 10)

        assertEquals(0, credits.size)
    }
}
