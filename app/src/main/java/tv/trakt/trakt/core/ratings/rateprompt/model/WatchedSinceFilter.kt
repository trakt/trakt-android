package tv.trakt.trakt.core.ratings.rateprompt.model

import java.time.Duration
import java.time.Instant

private val ClockTolerance: Duration = Duration.ofMinutes(1)

/** Media watched after [since], or all of it when there is no limit. */
internal fun List<RatePromptMedia>.watchedSince(since: Instant?): List<RatePromptMedia> {
    if (since == null) {
        return this
    }

    val cutoff = since.minus(ClockTolerance)
    return filter { it.watchedAt >= cutoff }
}
