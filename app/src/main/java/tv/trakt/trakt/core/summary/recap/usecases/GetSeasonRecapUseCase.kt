package tv.trakt.trakt.core.summary.recap.usecases

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.data.local.RecapLocalSource
import tv.trakt.trakt.common.data.remote.RecapRemoteSource
import tv.trakt.trakt.common.data.remote.ShowsRemoteSource
import tv.trakt.trakt.common.helpers.coil.withFallback
import tv.trakt.trakt.common.helpers.extensions.isTraktUnknown
import tv.trakt.trakt.common.model.Images
import tv.trakt.trakt.common.model.Season
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.fromDto
import tv.trakt.trakt.common.model.recap.RecapLine
import tv.trakt.trakt.common.model.recap.SeasonRecap
import tv.trakt.trakt.common.model.recap.ShowRecapStory
import tv.trakt.trakt.core.featureflags.model.FeatureFlag
import tv.trakt.trakt.core.featureflags.usecases.FeatureFlagsUseCase
import tv.trakt.trakt.core.summary.recap.model.CaughtUp

internal class GetSeasonRecapUseCase(
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val showsRemoteSource: ShowsRemoteSource,
    private val recapRemoteSource: RecapRemoteSource,
    private val recapLocalSource: RecapLocalSource,
    private val featureFlagsUseCase: FeatureFlagsUseCase,
) {
    suspend fun hasCachedSeasons(showId: TraktId): Boolean {
        return recapLocalSource.getSeasons(showId) != null
    }

    suspend fun getCaughtUp(
        showId: TraktId,
        refresh: Boolean = false,
    ): CaughtUp? {
        val progress = when {
            loadUserProgressUseCase.isShowsLoaded() -> loadUserProgressUseCase.loadLocalShows()
            else -> loadUserProgressUseCase.loadShowsProgress(notifyUpdate = false)
        }.firstOrNull { it.showId == showId } ?: return null

        val watched = progress.seasons.associate { season ->
            season.number to season.episodes.count { it.plays.isNotEmpty() }
        }

        val seasons = recapLocalSource.getSeasons(showId).takeUnless { refresh }
            ?: loadSeasons(showId)

        val finished = seasons.filter { (watched[it.number] ?: 0) >= (it.airedEpisodes ?: 0) }
        val latest = finished.maxByOrNull { it.number } ?: return null

        return CaughtUp(
            season = latest.number,
            episodes = latest.airedEpisodes ?: 0,
            seasons = seasons.map {
                CaughtUp.Season(
                    number = it.number,
                    year = it.firstAired?.takeUnless { date -> date.toInstant().isTraktUnknown() }?.year,
                    episodes = it.airedEpisodes ?: 0,
                )
            }.toImmutableList(),
        )
    }

    private suspend fun loadSeasons(showId: TraktId): List<Season> {
        val seasons = showsRemoteSource.getSeasons(showId)
            .map { Season.fromDto(it) }
            .filter { !it.isSpecial && (it.airedEpisodes ?: 0) > 0 }
        recapLocalSource.upsertSeasons(showId = showId, seasons = seasons)
        return seasons
    }

    suspend fun getRecap(
        showId: TraktId,
        season: Int,
        isVip: Boolean,
    ): SeasonRecap? {
        val key = RecapLocalSource.Key(showId = showId, season = season, isVip = isVip)
        val recap = recapLocalSource.getRecap(key)
            ?: recapRemoteSource.getSeasonRecap(showId, season)
                ?.let(SeasonRecap::fromDto)
                ?.also { recapLocalSource.upsertRecap(key = key, recap = it) }

        return recap?.copy(lines = withPortraits(recap.lines, showId, season))
    }

    suspend fun getStory(
        showId: TraktId,
        through: Int,
        isVip: Boolean,
    ): ShowRecapStory? {
        val key = RecapLocalSource.Key(showId = showId, season = through, isVip = isVip)
        val story = recapLocalSource.getStory(key)
            ?: recapRemoteSource.getShowRecapStory(showId, through)
                ?.let(ShowRecapStory::fromDto)
                ?.also { recapLocalSource.upsertStory(key = key, story = it) }

        return story?.copy(lines = withPortraits(story.lines, showId, through))
    }

    private suspend fun withPortraits(
        lines: ImmutableList<RecapLine>,
        showId: TraktId,
        season: Int,
    ): ImmutableList<RecapLine> {
        if (!featureFlagsUseCase.isEnabled(FeatureFlag.CharacterPortraits)) {
            return lines
        }

        return lines.map { line ->
            line.copy(
                people = line.people.map { person ->
                    val portraits = Images.forSeasonCharacter(
                        showId = showId,
                        season = season,
                        personId = person.id,
                    ).getPortraitUrls(Images.Size.Thumb)

                    person.copy(
                        portraitUrl = portraits.drop(1).fold(portraits.firstOrNull()) { url, fallback ->
                            url.withFallback(fallback)
                        },
                    )
                }.toImmutableList(),
            )
        }.toImmutableList()
    }
}
