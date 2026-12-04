package tv.trakt.trakt.core.summary.recap.ui

import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.recap.RecapLine
import tv.trakt.trakt.common.model.recap.SeasonRecap
import tv.trakt.trakt.common.model.recap.ShowRecapStory
import tv.trakt.trakt.core.summary.recap.model.CaughtUp

internal object RecapPreviewData {
    val caughtUp = CaughtUp(
        season = 2,
        episodes = 10,
        seasons = listOf(1, 2, 3),
    )

    val lines = persistentListOf(
        RecapLine(
            text = "Mark finally learns the truth about **Lumon** and refuses to go back to the severed floor.",
            people = persistentListOf(
                RecapLine.Person(
                    id = TraktId(1),
                    slug = SlugId("adam-scott"),
                    name = "Adam Scott",
                    character = "Mark Scout",
                    headshotUrl = null,
                ),
            ),
        ),
        RecapLine(
            text = "Helly and Irving are left stranded on opposite sides of the testing floor.",
            people = persistentListOf(
                RecapLine.Person(
                    id = TraktId(2),
                    slug = SlugId("britt-lower"),
                    name = "Britt Lower",
                    character = "Helly R.",
                    headshotUrl = null,
                ),
                RecapLine.Person(
                    id = TraktId(3),
                    slug = SlugId("john-turturro"),
                    name = "John Turturro",
                    character = null,
                    headshotUrl = null,
                ),
            ),
        ),
        RecapLine(
            text = "Nobody knows what the goats are for.",
            people = persistentListOf(),
        ),
    )

    val chapters = persistentListOf(
        SeasonRecap.Chapter(
            key = "outie",
            title = "The Outie Problem",
            body = "Mark's outie starts asking questions that his innie cannot answer.",
        ),
        SeasonRecap.Chapter(
            key = "overtime",
            title = "Overtime Contingency",
            body = "Dylan triggers the contingency and the innies wake up in the outside world.",
        ),
    )

    val recap = SeasonRecap(
        season = 2,
        summary = "The innies return to a changed Lumon.\n\n" +
            "Mark pushes to reintegrate while the board tightens control.",
        keyPoints = persistentListOf(
            "Mark begins reintegration.",
            "Helly's identity is exposed to the team.",
            "The Overtime Contingency is triggered again.",
        ),
        lines = lines,
        attribution = "https://www.wikipedia.org",
        chapters = chapters,
        hasStory = true,
    )

    val story = ShowRecapStory(
        segments = persistentListOf(
            ShowRecapStory.Segment(
                season = 1,
                text = "Four Lumon employees discover their work selves are prisoners of the company.",
            ),
            ShowRecapStory.Segment(
                season = 2,
                text = "The innies fight back while the outies uncover what Lumon is really building.",
            ),
        ),
        lines = lines,
    )
}
