package tv.trakt.trakt.core.summary.episodes.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tv.trakt.trakt.common.model.Episode
import tv.trakt.trakt.common.model.Show
import tv.trakt.trakt.core.main.di.MAIN_PREFERENCES
import tv.trakt.trakt.core.summary.episodes.EpisodeDetailsViewModel
import tv.trakt.trakt.core.summary.episodes.delegates.EpisodeTabsDelegate
import tv.trakt.trakt.core.summary.episodes.delegates.EpisodeUserRatingDelegate
import tv.trakt.trakt.core.summary.episodes.features.actors.usecases.GetEpisodeDirectorUseCase
import tv.trakt.trakt.core.summary.episodes.features.context.more.EpisodeDetailsContextViewModel
import tv.trakt.trakt.core.summary.episodes.features.info.usecase.GetEpisodeStatsUseCase
import tv.trakt.trakt.core.summary.episodes.features.season.EpisodeSeasonViewModel
import tv.trakt.trakt.core.summary.episodes.features.season.usecases.GetEpisodeSeasonUseCase
import tv.trakt.trakt.core.summary.episodes.features.season.usecases.HasSkippedEpisodesUseCase
import tv.trakt.trakt.core.summary.episodes.features.socials.GetEpisodeSocialsUseCase
import tv.trakt.trakt.core.summary.episodes.features.streaming.EpisodeStreamingsViewModel
import tv.trakt.trakt.core.summary.episodes.features.swipehint.EpisodeSwipeHintViewModel
import tv.trakt.trakt.core.summary.episodes.usecases.EpisodeSwipeHintUseCase
import tv.trakt.trakt.core.summary.episodes.usecases.GetEpisodeDetailsUseCase
import tv.trakt.trakt.core.summary.episodes.usecases.GetEpisodeRatingsUseCase

internal val episodeDetailsModule = module {
    factoryOf(::GetEpisodeDetailsUseCase)
    factoryOf(::GetEpisodeRatingsUseCase)
    factoryOf(::GetEpisodeDirectorUseCase)
    factoryOf(::GetEpisodeSeasonUseCase)
    factoryOf(::HasSkippedEpisodesUseCase)
    factoryOf(::GetEpisodeStatsUseCase)
    factoryOf(::GetEpisodeSocialsUseCase)

    factory {
        EpisodeSwipeHintUseCase(
            dataStore = get(named(MAIN_PREFERENCES)),
        )
    }

    factoryOf(EpisodeUserRatingDelegate::Factory)
    factoryOf(EpisodeTabsDelegate::Factory)
    viewModelOf(::EpisodeDetailsViewModel)
    viewModelOf(::EpisodeSwipeHintViewModel)

    viewModel { (show: Show, episode: Episode) ->
        EpisodeSeasonViewModel(
            show = show,
            episode = episode,
            getSeasonDetailsUseCase = get(),
            hasSkippedEpisodesUseCase = get(),
            loadUserProgressUseCase = get(),
            updateEpisodeHistoryUseCase = get(),
            dataChanges = get(),
            sessionManager = get(),
            getSpoilerStateUseCase = get(),
            analytics = get(),
        )
    }

    viewModel { (show: Show, episode: Episode) ->
        EpisodeStreamingsViewModel(
            show = show,
            episode = episode,
            sessionManager = get(),
            getStreamingsUseCase = get(),
            analytics = get(),
        )
    }

    viewModel { (show: Show, episode: Episode) ->
        EpisodeDetailsContextViewModel(
            show = show,
            episode = episode,
            sessionManager = get(),
            getStreamingsUseCase = get(),
            analytics = get(),
        )
    }
}
