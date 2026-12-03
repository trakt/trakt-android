package tv.trakt.trakt.app.core.details.episode.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.app.core.details.episode.EpisodeDetailsViewModel
import tv.trakt.trakt.app.core.details.episode.delegates.EpisodeHistoryDelegate
import tv.trakt.trakt.app.core.details.episode.delegates.EpisodeUserRatingDelegate
import tv.trakt.trakt.app.core.details.episode.usecases.GetCastCrewUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.GetCommentsUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.GetEpisodeDetailsUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.GetEpisodeHistoryUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.GetEpisodeSeasonUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.GetExternalRatingsUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.collection.ChangeHistoryUseCase
import tv.trakt.trakt.app.core.details.episode.usecases.streamings.GetPlexUseCase

internal val episodeDetailsModule = module {

    factoryOf(::GetEpisodeDetailsUseCase)

    factoryOf(::GetExternalRatingsUseCase)

    factoryOf(::GetPlexUseCase)

    factoryOf(::GetCastCrewUseCase)

    factoryOf(::GetCommentsUseCase)

    factoryOf(::GetEpisodeSeasonUseCase)

    factoryOf(::GetEpisodeHistoryUseCase)

    factoryOf(::ChangeHistoryUseCase)

    factoryOf(EpisodeHistoryDelegate::Factory)
    factoryOf(EpisodeUserRatingDelegate::Factory)
    viewModelOf(::EpisodeDetailsViewModel)
}
