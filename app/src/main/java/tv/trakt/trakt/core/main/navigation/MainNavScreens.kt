package tv.trakt.trakt.core.main.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import tv.trakt.trakt.common.core.search.model.SearchInput
import tv.trakt.trakt.common.model.Images.Size
import tv.trakt.trakt.common.model.MediaType.Episode
import tv.trakt.trakt.common.model.MediaType.Movie
import tv.trakt.trakt.common.model.MediaType.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.discover.DiscoverSection
import tv.trakt.trakt.common.model.streamings.YouTubeSpecial
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.billing.navigation.billingScreen
import tv.trakt.trakt.core.billing.navigation.navigateToBilling
import tv.trakt.trakt.core.calendar.model.CalendarSource
import tv.trakt.trakt.core.calendar.model.CalendarView
import tv.trakt.trakt.core.calendar.navigation.calendarMonthlyScreen
import tv.trakt.trakt.core.calendar.navigation.calendarScreen
import tv.trakt.trakt.core.calendar.navigation.navigateToCalendar
import tv.trakt.trakt.core.calendar.navigation.switchCalendarView
import tv.trakt.trakt.core.comments.navigation.commentsScreen
import tv.trakt.trakt.core.comments.navigation.navigateToComments
import tv.trakt.trakt.core.discover.navigation.discoverScreen
import tv.trakt.trakt.core.discover.navigation.navigateToDiscover
import tv.trakt.trakt.core.discover.sections.all.navigation.discoverAllScreen
import tv.trakt.trakt.core.discover.sections.all.navigation.navigateToDiscoverAll
import tv.trakt.trakt.core.home.navigation.homeScreen
import tv.trakt.trakt.core.home.navigation.navigateToHome
import tv.trakt.trakt.core.home.sections.activity.features.all.navigation.homeActivityPersonalScreen
import tv.trakt.trakt.core.home.sections.activity.features.all.navigation.navigateToAllActivityPersonal
import tv.trakt.trakt.core.home.sections.upnext.features.all.navigation.homeUpNextScreen
import tv.trakt.trakt.core.home.sections.upnext.features.all.navigation.navigateToAllUpNext
import tv.trakt.trakt.core.home.sections.watchlist.features.all.navigation.homeWatchlistScreen
import tv.trakt.trakt.core.home.sections.watchlist.features.all.navigation.navigateToAllHomeWatchlist
import tv.trakt.trakt.core.inreview.navigation.inReviewScreen
import tv.trakt.trakt.core.lists.features.addfrom.navigation.addFromListsScreen
import tv.trakt.trakt.core.lists.features.addfrom.navigation.navigateToAddFromLists
import tv.trakt.trakt.core.lists.features.all.navigation.allListsScreen
import tv.trakt.trakt.core.lists.features.all.navigation.navigateToAllLists
import tv.trakt.trakt.core.lists.features.convert.navigation.navigateToConvertedSmartList
import tv.trakt.trakt.core.lists.features.convert.navigation.navigateToSmartListConvert
import tv.trakt.trakt.core.lists.features.convert.navigation.smartListConvertScreen
import tv.trakt.trakt.core.lists.features.details.navigation.listDetailsScreen
import tv.trakt.trakt.core.lists.features.details.navigation.navigateToListDetails
import tv.trakt.trakt.core.lists.features.reorder.lists.navigation.listsReorderScreen
import tv.trakt.trakt.core.lists.features.reorder.lists.navigation.navigateToListsReorder
import tv.trakt.trakt.core.lists.features.reorder.navigation.listReorderScreen
import tv.trakt.trakt.core.lists.features.reorder.navigation.navigateToListReorder
import tv.trakt.trakt.core.lists.features.reorder.watchlist.navigation.navigateToWatchlistReorder
import tv.trakt.trakt.core.lists.features.reorder.watchlist.navigation.watchlistReorderScreen
import tv.trakt.trakt.core.lists.features.smart.navigation.createSmartListScreen
import tv.trakt.trakt.core.lists.features.smart.navigation.navigateToCreateSmartList
import tv.trakt.trakt.core.lists.features.smart.navigation.navigateToEditSmartList
import tv.trakt.trakt.core.lists.navigation.listsScreen
import tv.trakt.trakt.core.lists.sections.personal.features.all.navigation.allPersonalListScreen
import tv.trakt.trakt.core.lists.sections.personal.features.all.navigation.navigateToPersonalList
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType
import tv.trakt.trakt.core.lists.sections.smart.details.navigation.navigateToSmartListDetails
import tv.trakt.trakt.core.lists.sections.smart.details.navigation.smartListDetailsScreen
import tv.trakt.trakt.core.lists.sections.watchlist.features.all.navigation.allWatchlistScreen
import tv.trakt.trakt.core.lists.sections.watchlist.features.all.navigation.navigateToWatchlist
import tv.trakt.trakt.core.mixtape.navigation.closeMixtape
import tv.trakt.trakt.core.mixtape.navigation.mixtapeResultsScreen
import tv.trakt.trakt.core.mixtape.navigation.mixtapeScreen
import tv.trakt.trakt.core.mixtape.navigation.navigateToMixtape
import tv.trakt.trakt.core.mixtape.navigation.navigateToMixtapeResults
import tv.trakt.trakt.core.mixtape.navigation.restartMixtape
import tv.trakt.trakt.core.profile.navigation.navigateToProfile
import tv.trakt.trakt.core.profile.navigation.profileScreen
import tv.trakt.trakt.core.profile.sections.activity.all.navigation.navigateToProfileActivity
import tv.trakt.trakt.core.profile.sections.activity.all.navigation.profileAllActivityScreen
import tv.trakt.trakt.core.profile.sections.favorites.all.navigation.allFavoritesScreen
import tv.trakt.trakt.core.profile.sections.favorites.all.navigation.navigateToFavorites
import tv.trakt.trakt.core.profile.sections.leaderboard.navigation.leaderboardScreen
import tv.trakt.trakt.core.profile.sections.leaderboard.navigation.navigateToLeaderboard
import tv.trakt.trakt.core.profile.sections.library.all.navigation.allLibraryScreen
import tv.trakt.trakt.core.profile.sections.library.all.navigation.navigateToLibrary
import tv.trakt.trakt.core.profile.sections.progress.all.navigation.allProgressScreen
import tv.trakt.trakt.core.profile.sections.progress.all.navigation.navigateToProgress
import tv.trakt.trakt.core.profile.sections.social.all.navigation.allProfileSocialScreen
import tv.trakt.trakt.core.profile.sections.social.all.navigation.navigateToProfileSocial
import tv.trakt.trakt.core.search.features.game.navigation.gameScreen
import tv.trakt.trakt.core.search.features.game.navigation.navigateToGame
import tv.trakt.trakt.core.search.navigation.navigateToSearch
import tv.trakt.trakt.core.search.navigation.searchScreen
import tv.trakt.trakt.core.settings.features.younify.navigation.navigateToYounify
import tv.trakt.trakt.core.settings.features.younify.navigation.younifyScreen
import tv.trakt.trakt.core.settings.navigation.navigateToBlockedUsers
import tv.trakt.trakt.core.settings.navigation.navigateToHistoryAnalysis
import tv.trakt.trakt.core.settings.navigation.navigateToSettings
import tv.trakt.trakt.core.settings.navigation.navigateToSettingsCategory
import tv.trakt.trakt.core.settings.navigation.navigateToUsage
import tv.trakt.trakt.core.settings.navigation.settingsScreen
import tv.trakt.trakt.core.streamings.navigation.allStreamingsScreen
import tv.trakt.trakt.core.streamings.navigation.navigateToEpisodeStreamings
import tv.trakt.trakt.core.streamings.navigation.navigateToMovieStreamings
import tv.trakt.trakt.core.streamings.navigation.navigateToShowStreamings
import tv.trakt.trakt.core.summary.awards.navigation.awardsScreen
import tv.trakt.trakt.core.summary.awards.navigation.navigateToAwards
import tv.trakt.trakt.core.summary.credits.navigation.allCreditsScreen
import tv.trakt.trakt.core.summary.credits.navigation.navigateToAllCredits
import tv.trakt.trakt.core.summary.episodes.navigation.episodeDetailsScreen
import tv.trakt.trakt.core.summary.episodes.navigation.navigateToEpisode
import tv.trakt.trakt.core.summary.history.model.MediaHistoryType
import tv.trakt.trakt.core.summary.history.navigation.mediaHistoryScreen
import tv.trakt.trakt.core.summary.history.navigation.navigateToMediaHistory
import tv.trakt.trakt.core.summary.lore.navigation.loreScreen
import tv.trakt.trakt.core.summary.lore.navigation.navigateToLore
import tv.trakt.trakt.core.summary.movies.navigation.movieDetailsScreen
import tv.trakt.trakt.core.summary.movies.navigation.navigateToMovie
import tv.trakt.trakt.core.summary.people.all.allPersonCreditsScreen
import tv.trakt.trakt.core.summary.people.all.navigateToAllPersonCredits
import tv.trakt.trakt.core.summary.people.navigation.navigateToPerson
import tv.trakt.trakt.core.summary.people.navigation.personDetailsScreen
import tv.trakt.trakt.core.summary.recap.navigation.navigateToRecap
import tv.trakt.trakt.core.summary.recap.navigation.recapScreen
import tv.trakt.trakt.core.summary.sentiment.navigation.navigateToSentiment
import tv.trakt.trakt.core.summary.sentiment.navigation.sentimentScreen
import tv.trakt.trakt.core.summary.shows.features.seasons.all.navigation.allShowSeasonsScreen
import tv.trakt.trakt.core.summary.shows.features.seasons.all.navigation.navigateToAllShowSeasons
import tv.trakt.trakt.core.summary.shows.navigation.navigateToShow
import tv.trakt.trakt.core.summary.shows.navigation.showDetailsScreen
import tv.trakt.trakt.core.summary.soundtrack.all.navigation.allSoundtrackScreen
import tv.trakt.trakt.core.summary.soundtrack.all.navigation.navigateToAllSoundtrack
import tv.trakt.trakt.core.today.overview.navigation.navigateToTodayOverview
import tv.trakt.trakt.core.today.overview.navigation.todayOverviewScreen
import tv.trakt.trakt.core.today.stories.navigation.navigateToTodayStories
import tv.trakt.trakt.core.today.stories.navigation.todayStoriesScreen
import tv.trakt.trakt.core.trivia.navigation.navigateToTrivia
import tv.trakt.trakt.core.trivia.navigation.triviaScreen
import tv.trakt.trakt.core.userprofile.navigation.navigateToUserProfile
import tv.trakt.trakt.core.userprofile.navigation.userProfileScreen
import tv.trakt.trakt.core.userprofile.sections.favorites.all.allUserProfileFavoritesScreen
import tv.trakt.trakt.core.userprofile.sections.favorites.all.navigateToAllUserProfileFavorites
import tv.trakt.trakt.core.userprofile.sections.history.all.allUserProfileHistoryScreen
import tv.trakt.trakt.core.userprofile.sections.history.all.navigateToAllUserProfileHistory
import tv.trakt.trakt.core.userprofile.sections.lists.all.allUserProfileListsScreen
import tv.trakt.trakt.core.userprofile.sections.lists.all.navigateToAllUserProfileLists
import tv.trakt.trakt.helpers.player.navigation.navigateToYouTubePlayer
import tv.trakt.trakt.helpers.player.navigation.youTubePlayerScreen

internal fun NavGraphBuilder.homeScreens(
    controller: NavHostController,
    userLoading: Boolean,
    userId: TraktId?,
    onNavigateToCalendar: (CalendarView) -> Unit,
) {
    with(controller) {
        homeScreen(
            userLoading = userLoading,
            onNavigateToShow = ::navigateToShow,
            onNavigateToDiscover = ::navigateToDiscover,
            onNavigateToCalendar = onNavigateToCalendar,
            onNavigateToMovie = ::navigateToMovie,
            onNavigateToEpisode = ::navigateToEpisode,
            onNavigateToAllUpNext = ::navigateToAllUpNext,
            onNavigateToAllPersonal = { navigateToAllActivityPersonal(filtersEnabled = true) },
            onNavigateToTodayOverview = ::navigateToTodayOverview,
            onNavigateToAllWatchlist = ::navigateToAllHomeWatchlist,
            onNavigateToAllRecommended = { navigateToDiscoverAll(DiscoverSection.Recommended) },
            onNavigateToVip = { navigateToBilling(source = it) },
            onNavigateToToday = ::navigateToTodayStories,
            onNavigateToList = { navigateToListDetails(it) },
        )

        todayStoriesScreen(
            onNavigateToUser = { user ->
                navigateToUserProfile(
                    user = user,
                    currentUserId = userId,
                )
            },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToSocial = {
                popBackStack()
                navigateToTodayOverview()
            },
            onNavigateBack = { popBackStack() },
        )

        todayOverviewScreen(
            onNavigateBack = { popBackStack() },
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateToUser = { user ->
                navigateToUserProfile(
                    user = user,
                    currentUserId = userId,
                )
            },
            onNavigateToStories = { key, day -> navigateToTodayStories(startKey = key, overviewDay = day) },
        )

        homeUpNextScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateBack = { popBackStack() },
        )

        homeWatchlistScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateBack = { popBackStack() },
            onNavigateToList = { navigateToListDetails(it) },
        )

        homeActivityPersonalScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.discoverScreens(controller: NavHostController) {
    with(controller) {
        discoverScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateToAllTrending = {
                navigateToDiscoverAll(DiscoverSection.Trending)
            },
            onNavigateToAllPopular = {
                navigateToDiscoverAll(DiscoverSection.Popular)
            },
            onNavigateToAllAnticipated = {
                navigateToDiscoverAll(DiscoverSection.Anticipated)
            },
            onNavigateToAllReleases = { view ->
                navigateToCalendar(view, CalendarSource.Releases)
            },
            onNavigateToVip = {
                navigateToBilling(source = VipUpsellSource.NavbarMobile)
            },
            onNavigateToMixtape = { navigateToMixtape() },
            onNavigateToList = { navigateToListDetails(it) },
        )
        mixtapeScreen(
            onNavigateBack = { popBackStack() },
            onNavigateToResults = { type, picks -> navigateToMixtapeResults(type, picks) },
        )
        mixtapeResultsScreen(
            onNavigateBack = { popBackStack() },
            onNavigateClose = { closeMixtape() },
            onNavigateStartOver = { restartMixtape(it) },
        )
        discoverAllScreen(
            onNavigateBack = { popBackStack() },
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToCreateSmartList = { navigateToCreateSmartList(it) },
            onNavigateToList = { navigateToListDetails(it) },
        )
    }
}

internal fun NavGraphBuilder.showsScreens(
    controller: NavHostController,
    userId: TraktId?,
) {
    with(controller) {
        showDetailsScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToComments = { show, filter ->
                navigateToComments(
                    mediaId = show.ids.trakt,
                    mediaType = Show,
                    mediaImage = show.images?.getFanartUrl(),
                    mediaTitle = show.title,
                    filter = filter,
                    mediaEpisodes = show.airedEpisodes,
                )
            },
            onNavigateToList = { show, list ->
                navigateToListDetails(
                    list = list,
                    mediaId = show.ids.trakt,
                    mediaType = listOf(Show),
                    mediaImage = show.images?.getFanartUrl(),
                )
            },
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateToPerson = { show, person, role ->
                navigateToPerson(
                    personId = person.ids.trakt,
                    sourceMediaId = show.ids.trakt,
                    backdropUrl = show.images?.getFanartUrl(Size.Thumb),
                    creditsRole = role,
                )
            },
            onNavigateToPersonLink = { show, slug ->
                navigateToPerson(
                    personSlug = slug,
                    sourceMediaId = show.ids.trakt,
                    backdropUrl = show.images?.getFanartUrl(Size.Thumb),
                )
            },
            onNavigateToTrivia = { show ->
                navigateToTrivia(
                    mediaId = show.ids.trakt,
                    mediaType = Show,
                    mediaImage = show.images?.getFanartUrl(),
                    mediaTitle = show.title,
                    navSource = "show_summary",
                )
            },
            onNavigateToLore = { show ->
                navigateToLore(
                    mediaId = show.ids.trakt,
                    mediaType = Show,
                    mediaTitle = show.title,
                    mediaImage = show.images?.getFanartUrl(),
                )
            },
            onNavigateToAwards = { show ->
                navigateToAwards(
                    mediaId = show.ids.trakt,
                    mediaType = Show,
                    mediaTitle = show.title,
                    mediaImage = show.images?.getFanartUrl(),
                )
            },
            onNavigateToRecap = { show ->
                navigateToRecap(
                    showId = show.ids.trakt,
                    showTitle = show.title,
                    showImage = show.images?.getFanartUrl(),
                )
            },
            onNavigateToSentiment = { show, insights ->
                navigateToSentiment(
                    mediaId = show.ids.trakt,
                    mediaType = Show,
                    insights = insights,
                    mediaTitle = show.title,
                    mediaImage = show.images?.getFanartUrl(),
                    navSource = "show_summary",
                )
            },
            onNavigateToTrailer = { navigateToYouTubePlayer(it) },
            onNavigateToExtra = { navigateToYouTubePlayer(it.url) },
            onNavigateToAllSeasons = { show, initialSeason ->
                navigateToAllShowSeasons(
                    showId = show.ids.trakt,
                    initialSeason = initialSeason,
                    backgroundUrl = show.images?.getFanartUrl(),
                )
            },
            onNavigateToHistory = { show, watched ->
                navigateToMediaHistory(
                    mediaType = MediaHistoryType.Show,
                    mediaId = show.ids.trakt,
                    mediaTitle = show.title,
                    watched = watched,
                    backgroundUrl = show.images?.getFanartUrl(),
                )
            },
            onNavigateToAllStreamings = { show ->
                navigateToShowStreamings(
                    showId = show.ids.trakt,
                    showTitle = show.title,
                    backgroundUrl = show.images?.getFanartUrl(),
                )
            },
            onNavigateToAllCredits = { show ->
                navigateToAllCredits(
                    mediaId = show.ids.trakt,
                    mediaType = Show,
                    mediaTitle = show.title,
                    backgroundUrl = show.images?.getFanartUrl(),
                )
            },
            onNavigateToAllSoundtrack = { show, currentSeason ->
                navigateToAllSoundtrack(
                    mediaId = show.ids.trakt,
                    mediaType = Show,
                    mediaTitle = show.title,
                    posterUrl = show.images?.getPosterUrl(),
                    backgroundUrl = show.images?.getFanartUrl(),
                    currentSeason = currentSeason,
                )
            },
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateToWatchlist = { navigateToWatchlist() },
            onNavigateVip = { navigateToBilling(source = it) },
            onNavigateBack = { popBackStack() },
            onNavigateToCustomList = { navigateToListDetails(it) },
        )
    }
}

internal fun NavGraphBuilder.episodesScreens(
    controller: NavHostController,
    userId: TraktId?,
) {
    with(controller) {
        episodeDetailsScreen(
            onShowClick = {
                navigateToShow(it.ids.trakt)
            },
            onEpisodeCLick = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onCommentsClick = { show, episode, filter ->
                navigateToComments(
                    episodeId = episode.ids.trakt,
                    showId = show.ids.trakt,
                    showImage = show.images?.getFanartUrl(),
                    showTitle = show.title,
                    seasonEpisode = episode.seasonEpisode,
                    filter = filter,
                )
            },
            onPersonClick = { show, _, person, role ->
                navigateToPerson(
                    personId = person.ids.trakt,
                    sourceMediaId = show.ids.trakt,
                    backdropUrl = show.images?.getFanartUrl(Size.Thumb),
                    creditsRole = role,
                )
            },
            onAllSeasonsClick = { show, season ->
                navigateToAllShowSeasons(
                    showId = show.ids.trakt,
                    initialSeason = season,
                    backgroundUrl = show.images?.getFanartUrl(),
                )
            },
            onNavigateToHistory = { show, episode, watched ->
                navigateToMediaHistory(
                    mediaType = MediaHistoryType.Episode,
                    mediaId = episode.ids.trakt,
                    mediaTitle = episode.title,
                    watched = watched,
                    backgroundUrl = show.images?.getFanartUrl(),
                )
            },
            onNavigateToAllStreamings = { show, episode ->
                navigateToEpisodeStreamings(
                    showId = show.ids.trakt,
                    episodeTitle = episode.title,
                    seasonEpisode = episode.seasonEpisode,
                    backgroundUrl = show.images?.getFanartUrl(),
                )
            },
            onNavigateToAllCredits = { show, episode ->
                navigateToAllCredits(
                    mediaId = show.ids.trakt,
                    mediaType = Episode,
                    mediaTitle = episode.title,
                    backgroundUrl = show.images?.getFanartUrl(),
                    season = episode.season,
                    episode = episode.number,
                )
            },
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateBack = { popBackStack() },
            onNavigateToList = { navigateToListDetails(it) },
        )
    }
}

internal fun NavGraphBuilder.moviesScreens(
    controller: NavHostController,
    userId: TraktId?,
) {
    with(controller) {
        movieDetailsScreen(
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToComments = { movie, filter ->
                navigateToComments(
                    mediaId = movie.ids.trakt,
                    mediaType = Movie,
                    mediaImage = movie.images?.getFanartUrl(),
                    mediaTitle = movie.title,
                    filter = filter,
                )
            },
            onNavigateToList = { movie, list ->
                navigateToListDetails(
                    list = list,
                    mediaId = movie.ids.trakt,
                    mediaType = listOf(Movie),
                    mediaImage = movie.images?.getFanartUrl(),
                )
            },
            onNavigateToPerson = { movie, person, role ->
                navigateToPerson(
                    personId = person.ids.trakt,
                    sourceMediaId = movie.ids.trakt,
                    backdropUrl = movie.images?.getFanartUrl(Size.Thumb),
                    creditsRole = role,
                )
            },
            onNavigateToPersonLink = { movie, slug ->
                navigateToPerson(
                    personSlug = slug,
                    sourceMediaId = movie.ids.trakt,
                    backdropUrl = movie.images?.getFanartUrl(Size.Thumb),
                )
            },
            onNavigateToTrivia = { movie ->
                navigateToTrivia(
                    mediaId = movie.ids.trakt,
                    mediaType = Movie,
                    mediaImage = movie.images?.getFanartUrl(),
                    mediaTitle = movie.title,
                    navSource = "movie_summary",
                )
            },
            onNavigateToAwards = { movie ->
                navigateToAwards(
                    mediaId = movie.ids.trakt,
                    mediaType = Movie,
                    mediaTitle = movie.title,
                    mediaImage = movie.images?.getFanartUrl(),
                )
            },
            onNavigateToLore = { movie ->
                navigateToLore(
                    mediaId = movie.ids.trakt,
                    mediaType = Movie,
                    mediaTitle = movie.title,
                    mediaImage = movie.images?.getFanartUrl(),
                )
            },
            onNavigateToSentiment = { movie, insights ->
                navigateToSentiment(
                    mediaId = movie.ids.trakt,
                    mediaType = Movie,
                    insights = insights,
                    mediaTitle = movie.title,
                    mediaImage = movie.images?.getFanartUrl(),
                    navSource = "movie_summary",
                )
            },
            onNavigateToTrailer = { navigateToYouTubePlayer(it) },
            onNavigateToExtra = { navigateToYouTubePlayer(it.url) },
            onNavigateToHistory = { movie, watched ->
                navigateToMediaHistory(
                    mediaType = MediaHistoryType.Movie,
                    mediaId = movie.ids.trakt,
                    mediaTitle = movie.title,
                    watched = watched,
                    backgroundUrl = movie.images?.getFanartUrl(),
                )
            },
            onNavigateToAllStreamings = { movie ->
                navigateToMovieStreamings(
                    movieId = movie.ids.trakt,
                    movieTitle = movie.title,
                    checkYouTubeSpecial = YouTubeSpecial.isSupported(movie.genres),
                    backgroundUrl = movie.images?.getFanartUrl(),
                )
            },
            onNavigateToAllCredits = { movie ->
                navigateToAllCredits(
                    mediaId = movie.ids.trakt,
                    mediaType = Movie,
                    mediaTitle = movie.title,
                    backgroundUrl = movie.images?.getFanartUrl(),
                )
            },
            onNavigateToAllSoundtrack = { movie ->
                navigateToAllSoundtrack(
                    mediaId = movie.ids.trakt,
                    mediaType = Movie,
                    mediaTitle = movie.title,
                    posterUrl = movie.images?.getPosterUrl(),
                    backgroundUrl = movie.images?.getFanartUrl(),
                )
            },
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateToWatchlist = { navigateToWatchlist() },
            onNavigateVip = { navigateToBilling(source = it) },
            onNavigateBack = { popBackStack() },
            onNavigateToCustomList = { navigateToListDetails(it) },
        )
    }
}

internal fun NavGraphBuilder.listsScreens(
    controller: NavHostController,
    userId: TraktId?,
    onShowMessage: (String) -> Unit,
) {
    with(controller) {
        listsScreen(
            onNavigateToProfile = { navigateToProfile() },
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToDiscover = { navigateToDiscover() },
            onNavigateToSearch = { navigateToSearch() },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToWatchlist = { navigateToWatchlist() },
            onNavigateToPersonalList = {
                navigateToPersonalList(
                    listId = it.ids.trakt.value,
                    listTitle = it.name,
                    listDescription = it.description,
                    listPrivacy = it.privacy,
                )
            },
            onNavigateToCustomList = { list ->
                navigateToListDetails(
                    list = list,
                    mediaId = (-1).toTraktId(),
                    mediaType = listOf(Show, Movie),
                    mediaImage = null,
                )
            },
            onNavigateToSmartList = { navigateToSmartListDetails(it) },
            onNavigateToCreateSmartList = { navigateToCreateSmartList() },
            onNavigateToEditSmartList = { navigateToEditSmartList(it) },
            onNavigateToSmartListTemplate = { filters, name -> navigateToCreateSmartList(filters, name) },
            onNavigateToSmartListTemplates = { navigateToAllLists(PersonalListType.Smart, templates = true) },
            onNavigateToListReorder = { navigateToListReorder(list = it) },
            onNavigateToAddFromLists = { navigateToAddFromLists(it) },
            onNavigateToConvertSmartList = { navigateToSmartListConvert(it) },
            onNavigateToAllLists = { navigateToAllLists(it) },
            onNavigateToVip = { navigateToBilling(source = VipUpsellSource.NavbarMobile) },
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
        )
        createSmartListScreen(
            onNavigateBack = { popBackStack() },
        )
        allListsScreen(
            onNavigateToList = {
                navigateToListDetails(
                    list = it,
                    mediaId = (-1).toTraktId(),
                    mediaType = listOf(Show, Movie),
                    mediaImage = null,
                )
            },
            onNavigateToPersonalList = {
                navigateToPersonalList(
                    listId = it.ids.trakt.value,
                    listTitle = it.name,
                    listDescription = it.description,
                    listPrivacy = it.privacy,
                )
            },
            onNavigateToSmartList = { navigateToSmartListDetails(it) },
            onNavigateToCreateSmartList = { navigateToCreateSmartList() },
            onNavigateToEditSmartList = { navigateToEditSmartList(it) },
            onNavigateToSmartListTemplate = { filters, name -> navigateToCreateSmartList(filters, name) },
            onNavigateToListReorder = { navigateToListReorder(list = it) },
            onNavigateToAddFromLists = { navigateToAddFromLists(it) },
            onNavigateToListsReorder = { navigateToListsReorder() },
            onNavigateBack = { popBackStack() },
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
        )
        allWatchlistScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToReorder = { navigateToWatchlistReorder() },
            onNavigateToCreateSmartList = { navigateToCreateSmartList(it) },
            onNavigateBack = { popBackStack() },
            onNavigateToList = { navigateToListDetails(it) },
        )
        allPersonalListScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateToReorder = { list ->
                navigateToListReorder(
                    list = list,
                )
            },
            onNavigateToPerson = { person ->
                navigateToPerson(
                    personId = person.ids.trakt,
                    sourceMediaId = null,
                    backdropUrl = null,
                )
            },
            onNavigateToAddFromLists = { navigateToAddFromLists(it) },
            onNavigateToConvertSmartList = { navigateToSmartListConvert(it.ids.trakt) },
            onNavigateToCreateSmartList = { navigateToCreateSmartList() },
            onNavigateToSmartListRedirect = {
                popBackStack()
                navigateToSmartListDetails(it)
            },
            onNavigateBack = { popBackStack() },
            onNavigateToList = { navigateToListDetails(it) },
        )
        listDetailsScreen(
            onNavigateBack = { popBackStack() },
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateToPerson = { person ->
                navigateToPerson(
                    personId = person.ids.trakt,
                    sourceMediaId = null,
                    backdropUrl = null,
                )
            },
            onNavigateToAddFromLists = { navigateToAddFromLists(it) },
            onNavigateToConvertSmartList = { navigateToSmartListConvert(it.ids.trakt) },
            onNavigateToCreateSmartList = { navigateToCreateSmartList() },
            onNavigateToSmartListRedirect = {
                popBackStack()
                navigateToSmartListDetails(it)
            },
            onNavigateToList = { navigateToListDetails(it) },
        )
        smartListConvertScreen(
            onNavigateBack = { popBackStack() },
            onNavigateToSmartList = { navigateToConvertedSmartList(it) },
        )

        smartListDetailsScreen(
            onNavigateBack = { popBackStack() },
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToEdit = { navigateToEditSmartList(it) },
            onNavigateToList = { navigateToListDetails(it) },
        )
        listReorderScreen(
            onNavigateBack = { popBackStack() },
        )
        addFromListsScreen(
            onNavigateBack = { popBackStack() },
            onShowMessage = onShowMessage,
        )
        listsReorderScreen(
            onNavigateBack = { popBackStack() },
        )
        watchlistReorderScreen(
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.searchScreens(
    controller: NavHostController,
    searchInput: SearchInput,
    userId: TraktId?,
    onSearchLoading: (Boolean) -> Unit,
) {
    with(controller) {
        searchScreen(
            searchInput = searchInput,
            onSearchLoading = onSearchLoading,
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToPerson = { navigateToPerson(it, null, null) },
            onNavigateToList = { list ->
                navigateToListDetails(
                    list = list,
                    mediaId = (-1).toTraktId(),
                    mediaType = listOf(Show, Movie),
                    mediaImage = null,
                )
            },
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateToGame = { navigateToGame() },
        )

        gameScreen(
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.profileScreens(
    controller: NavHostController,
    userId: TraktId?,
) {
    with(controller) {
        profileScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateToHistory = {
                navigateToAllActivityPersonal(filtersEnabled = false)
            },
            onNavigateToFavorites = { navigateToFavorites() },
            onNavigateToProgress = { navigateToProgress() },
            onNavigateToActivity = { navigateToProfileActivity() },
            onNavigateToLibrary = { navigateToLibrary() },
            onNavigateToDiscover = { navigateToDiscover() },
            onNavigateToSettings = { navigateToSettings() },
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateToSocial = { navigateToProfileSocial() },
            onNavigateToLeaderboard = { navigateToLeaderboard(it) },
            onNavigateToVip = { navigateToBilling(source = it) },
        )

        allFavoritesScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateBack = { popBackStack() },
        )

        allLibraryScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateBack = { popBackStack() },
        )

        allProgressScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateBack = { popBackStack() },
        )

        allProfileSocialScreen(
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateBack = { popBackStack() },
        )

        leaderboardScreen(
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateToVip = { navigateToBilling(source = VipUpsellSource.LeaderboardViewer) },
            onNavigateBack = { popBackStack() },
        )

        profileAllActivityScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.peopleScreens(controller: NavHostController) {
    with(controller) {
        personDetailsScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToAllCredits = { navigateToAllPersonCredits(it) },
            onNavigateBack = { popBackStack() },
            onNavigateToList = { navigateToListDetails(it) },
        )
        allPersonCreditsScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateBack = { popBackStack() },
            onNavigateToList = { navigateToListDetails(it) },
        )
    }
}

internal fun NavGraphBuilder.commentsScreens(
    controller: NavHostController,
    userId: TraktId?,
) {
    with(controller) {
        commentsScreen(
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.allShowSeasonsScreens(
    controller: NavHostController,
    userId: TraktId?,
) {
    with(controller) {
        allShowSeasonsScreen(
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateToPerson = { show, person, role ->
                navigateToPerson(
                    personId = person.ids.trakt,
                    sourceMediaId = show.ids.trakt,
                    backdropUrl = show.images?.getFanartUrl(Size.Thumb),
                    creditsRole = role,
                )
            },
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateBack = { popBackStack() },
            onNavigateToList = { navigateToListDetails(it) },
        )
    }
}

internal fun NavGraphBuilder.mediaHistoryScreens(controller: NavHostController) {
    with(controller) {
        mediaHistoryScreen(
            onNavigateToEpisode = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.triviaScreens(controller: NavHostController) {
    with(controller) {
        triviaScreen(
            onNavigateToPerson = { slug, trivia ->
                navigateToPerson(
                    personSlug = slug,
                    sourceMediaId = TraktId(trivia.mediaId),
                    backdropUrl = trivia.mediaImage,
                )
            },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.loreScreens(controller: NavHostController) {
    with(controller) {
        loreScreen(
            onNavigateToPerson = { slug, lore ->
                navigateToPerson(
                    personSlug = slug,
                    sourceMediaId = TraktId(lore.mediaId),
                    backdropUrl = lore.mediaImage,
                )
            },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToList = { navigateToListDetails(it) },
            onNavigateVip = { navigateToBilling(source = it) },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.awardsScreens(controller: NavHostController) {
    with(controller) {
        awardsScreen(
            onNavigateToPerson = { slug, awards ->
                navigateToPerson(
                    personSlug = slug,
                    sourceMediaId = TraktId(awards.mediaId),
                    backdropUrl = awards.mediaImage,
                )
            },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.recapScreens(controller: NavHostController) {
    with(controller) {
        recapScreen(
            onNavigateToPerson = { slug, recap ->
                navigateToPerson(
                    personSlug = slug,
                    sourceMediaId = TraktId(recap.showId),
                    backdropUrl = recap.showImage,
                )
            },
            onNavigateVip = { navigateToBilling(source = it) },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.allSoundtrackScreens(controller: NavHostController) {
    with(controller) {
        allSoundtrackScreen(
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.allCreditsScreens(controller: NavHostController) {
    with(controller) {
        allCreditsScreen(
            onNavigateToPerson = { destination, person, role ->
                navigateToPerson(
                    personId = person.ids.trakt,
                    sourceMediaId = destination.mediaId.toTraktId(),
                    backdropUrl = destination.backgroundUrl,
                    creditsRole = role,
                )
            },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.sentimentScreens(controller: NavHostController) {
    with(controller) {
        sentimentScreen(
            onNavigateVip = { source -> navigateToBilling(source = source) },
            onNavigateToPerson = { slug, sentiment ->
                navigateToPerson(
                    personSlug = slug,
                    sourceMediaId = TraktId(sentiment.mediaId),
                    backdropUrl = sentiment.mediaImage,
                )
            },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateToShow = { navigateToShow(it) },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.settingsScreens(controller: NavHostController) {
    with(controller) {
        settingsScreen(
            onNavigateHome = { navigateToHome() },
            onNavigateCategory = { navigateToSettingsCategory(it) },
            onNavigateYounify = { navigateToYounify() },
            onNavigateBlockedUsers = { navigateToBlockedUsers() },
            onNavigateHistoryAnalysis = { navigateToHistoryAnalysis() },
            onNavigateUsage = { navigateToUsage() },
            onNavigateVip = { navigateToBilling(source = it) },
            onNavigateBack = { popBackStack() },
        )

        younifyScreen(
            onNavigateToVip = { navigateToBilling(source = VipUpsellSource.ConnectedApps) },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.calendarScreens(controller: NavHostController) {
    with(controller) {
        calendarScreen(
            onEpisodeClick = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onShowClick = { navigateToShow(it) },
            onMovieClick = { navigateToMovie(it) },
            onViewClick = ::switchCalendarView,
            onNavigateBack = { popBackStack() },
            onNavigateToList = { navigateToListDetails(it) },
        )

        calendarMonthlyScreen(
            onEpisodeClick = { showId, episode ->
                navigateToEpisode(showId, episode)
            },
            onShowClick = { navigateToShow(it) },
            onMovieClick = { navigateToMovie(it) },
            onViewClick = ::switchCalendarView,
            onNavigateBack = { popBackStack() },
            onNavigateToList = { navigateToListDetails(it) },
        )
    }
}

internal fun NavGraphBuilder.billingScreens(controller: NavHostController) {
    with(controller) {
        billingScreen(
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.userProfileScreens(
    controller: NavHostController,
    userId: TraktId?,
) {
    with(controller) {
        userProfileScreen(
            onNavigateToShow = ::navigateToShow,
            onNavigateToMovie = ::navigateToMovie,
            onNavigateToEpisode = ::navigateToEpisode,
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateToAllHistory = ::navigateToAllUserProfileHistory,
            onNavigateToAllFavorites = ::navigateToAllUserProfileFavorites,
            onNavigateToAllLists = ::navigateToAllUserProfileLists,
            onNavigateToList = { list ->
                navigateToListDetails(
                    list = list,
                    mediaId = (-1).toTraktId(),
                    mediaType = listOf(Show, Movie),
                    mediaImage = null,
                )
            },
            onNavigateBack = ::popBackStack,
        )

        allUserProfileHistoryScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToEpisode = { showId, episode -> navigateToEpisode(showId, episode) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateBack = { popBackStack() },
        )

        allUserProfileFavoritesScreen(
            onNavigateToShow = { navigateToShow(it) },
            onNavigateToMovie = { navigateToMovie(it) },
            onNavigateBack = { popBackStack() },
        )

        allUserProfileListsScreen(
            onNavigateToList = { list ->
                navigateToListDetails(
                    list = list,
                    mediaId = (-1).toTraktId(),
                    mediaType = listOf(Show, Movie),
                    mediaImage = null,
                )
            },
            onNavigateToUser = {
                navigateToUserProfile(
                    user = it,
                    currentUserId = userId,
                )
            },
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.streamingsScreens(controller: NavHostController) {
    with(controller) {
        allStreamingsScreen(
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.inReviewScreens(controller: NavHostController) {
    with(controller) {
        inReviewScreen(
            onNavigateBack = { popBackStack() },
        )
    }
}

internal fun NavGraphBuilder.youTubePlayerScreens(controller: NavHostController) {
    with(controller) {
        youTubePlayerScreen(
            onNavigateBack = { popBackStack() },
        )
    }
}
