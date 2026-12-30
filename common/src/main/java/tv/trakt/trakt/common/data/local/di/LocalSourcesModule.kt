package tv.trakt.trakt.common.data.local.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import tv.trakt.trakt.common.core.search.data.local.people.SearchPeopleLocalSource
import tv.trakt.trakt.common.core.search.data.local.popular.PopularSearchLocalSource
import tv.trakt.trakt.common.data.local.AllActivityLocalSource
import tv.trakt.trakt.common.data.local.AnticipatedMoviesLocalSource
import tv.trakt.trakt.common.data.local.AnticipatedRecommendationsLocalSource
import tv.trakt.trakt.common.data.local.AnticipatedShowsLocalSource
import tv.trakt.trakt.common.data.local.DiscoverFreshnessLocalSource
import tv.trakt.trakt.common.data.local.EpisodeLocalSource
import tv.trakt.trakt.common.data.local.FollowedPeopleLocalSource
import tv.trakt.trakt.common.data.local.GettingStartedLocalSource
import tv.trakt.trakt.common.data.local.HomeUpNextLocalSource
import tv.trakt.trakt.common.data.local.HomeUpcomingLocalSource
import tv.trakt.trakt.common.data.local.HomeWatchlistLocalSource
import tv.trakt.trakt.common.data.local.LeaderboardLocalSource
import tv.trakt.trakt.common.data.local.ListsCollaborationsLocalSource
import tv.trakt.trakt.common.data.local.ListsLikedLocalSource
import tv.trakt.trakt.common.data.local.ListsPersonalLocalSource
import tv.trakt.trakt.common.data.local.ListsSmartLocalSource
import tv.trakt.trakt.common.data.local.LivingPosterLocalSource
import tv.trakt.trakt.common.data.local.LocalizedTitlesLocalSource
import tv.trakt.trakt.common.data.local.LoreLocalSource
import tv.trakt.trakt.common.data.local.MediaModeLocalSource
import tv.trakt.trakt.common.data.local.MixtapeLocalSource
import tv.trakt.trakt.common.data.local.MovieLocalSource
import tv.trakt.trakt.common.data.local.PeopleLocalSource
import tv.trakt.trakt.common.data.local.PopularMoviesLocalSource
import tv.trakt.trakt.common.data.local.PopularShowsLocalSource
import tv.trakt.trakt.common.data.local.PortraitTokenLocalSource
import tv.trakt.trakt.common.data.local.PosterLanguagesLocalSource
import tv.trakt.trakt.common.data.local.PushTokenLocalSource
import tv.trakt.trakt.common.data.local.RecapLocalSource
import tv.trakt.trakt.common.data.local.RecommendedMoviesLocalSource
import tv.trakt.trakt.common.data.local.RecommendedShowsLocalSource
import tv.trakt.trakt.common.data.local.ReleasesMoviesLocalSource
import tv.trakt.trakt.common.data.local.ReleasesShowsLocalSource
import tv.trakt.trakt.common.data.local.ShowLocalSource
import tv.trakt.trakt.common.data.local.SmartListFilterOptionsLocalSource
import tv.trakt.trakt.common.data.local.SmartListTemplatesLocalSource
import tv.trakt.trakt.common.data.local.SoundtrackLocalSource
import tv.trakt.trakt.common.data.local.StreamingLocalSource
import tv.trakt.trakt.common.data.local.TodaySeenLocalSource
import tv.trakt.trakt.common.data.local.TrendingMoviesLocalSource
import tv.trakt.trakt.common.data.local.TrendingShowsLocalSource
import tv.trakt.trakt.common.data.local.UserFavoritesLocalSource
import tv.trakt.trakt.common.data.local.UserLibraryLocalSource
import tv.trakt.trakt.common.data.local.UserLikedListsLocalSource
import tv.trakt.trakt.common.data.local.UserListsLocalSource
import tv.trakt.trakt.common.data.local.UserMediaReactionsLocalSource
import tv.trakt.trakt.common.data.local.UserProgressLocalSource
import tv.trakt.trakt.common.data.local.UserRatingsLocalSource
import tv.trakt.trakt.common.data.local.UserReactionsLocalSource
import tv.trakt.trakt.common.data.local.UserWatchlistLocalSource
import tv.trakt.trakt.common.data.local.UserWatchlistMinimalLocalSource
import java.io.File
import tv.trakt.trakt.common.core.tutorials.di.createStore as createMigratedStore

// File names predate the move to :common; renaming them would drop stored data.
private const val TODAY_PREFERENCES = "today_preferences_mobile"
private const val MOVIES_PREFERENCES = "movies_preferences"
private const val SHOWS_PREFERENCES = "shows_preferences"
private const val POSTER_LANGUAGES_PREFERENCES = "poster_languages"
private const val SEARCH_PREFERENCES = "search_preferences"
private const val GETTING_STARTED_PREFERENCES = "getting_started_preferences"
private const val PUSH_PREFERENCES = "push_preferences"
private const val MEDIA_MODE_PREFERENCES = "media_mode_preferences"
private const val LOCALIZED_TITLES_PREFERENCES = "localized_titles"
private const val PORTRAIT_TOKEN_PREFERENCES = "portrait_token"
private const val SMART_LIST_TEMPLATES_PREFERENCES = "smart_list_templates"
private const val ANTICIPATED_RECOMMENDATIONS_PREFERENCES = "anticipated_recommendations"

val localSourcesModule = module {
    singleOf(::AllActivityLocalSource)
    singleOf(::DiscoverFreshnessLocalSource)
    singleOf(::EpisodeLocalSource)
    singleOf(::HomeUpNextLocalSource)
    singleOf(::HomeUpcomingLocalSource)
    singleOf(::HomeWatchlistLocalSource)
    singleOf(::LeaderboardLocalSource)
    singleOf(::LivingPosterLocalSource)
    singleOf(::LoreLocalSource)
    singleOf(::RecapLocalSource)
    singleOf(::ListsCollaborationsLocalSource)
    singleOf(::ListsLikedLocalSource)
    singleOf(::ListsPersonalLocalSource)
    singleOf(::FollowedPeopleLocalSource)
    singleOf(::MixtapeLocalSource)
    singleOf(::ListsSmartLocalSource)
    singleOf(::MovieLocalSource)
    singleOf(::PeopleLocalSource)
    singleOf(::ShowLocalSource)
    singleOf(::SmartListFilterOptionsLocalSource)
    singleOf(::SoundtrackLocalSource)
    singleOf(::StreamingLocalSource)
    singleOf(::UserFavoritesLocalSource)
    singleOf(::UserLibraryLocalSource)
    singleOf(::UserLikedListsLocalSource)
    singleOf(::UserListsLocalSource)
    singleOf(::UserMediaReactionsLocalSource)
    singleOf(::UserProgressLocalSource)
    singleOf(::UserRatingsLocalSource)
    singleOf(::UserReactionsLocalSource)
    singleOf(::UserWatchlistLocalSource)
    singleOf(::UserWatchlistMinimalLocalSource)

    single {
        AnticipatedMoviesLocalSource(
            dataStore = get(named(MOVIES_PREFERENCES)),
        )
    }

    single {
        PopularMoviesLocalSource(
            dataStore = get(named(MOVIES_PREFERENCES)),
        )
    }

    single {
        RecommendedMoviesLocalSource(
            dataStore = get(named(MOVIES_PREFERENCES)),
        )
    }

    single {
        ReleasesMoviesLocalSource(
            dataStore = get(named(MOVIES_PREFERENCES)),
        )
    }

    single {
        TrendingMoviesLocalSource(
            dataStore = get(named(MOVIES_PREFERENCES)),
        )
    }

    single {
        AnticipatedShowsLocalSource(
            dataStore = get(named(SHOWS_PREFERENCES)),
        )
    }

    single {
        PopularShowsLocalSource(
            dataStore = get(named(SHOWS_PREFERENCES)),
        )
    }

    single {
        RecommendedShowsLocalSource(
            dataStore = get(named(SHOWS_PREFERENCES)),
        )
    }

    single {
        ReleasesShowsLocalSource(
            dataStore = get(named(SHOWS_PREFERENCES)),
        )
    }

    single {
        TrendingShowsLocalSource(
            dataStore = get(named(SHOWS_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(MOVIES_PREFERENCES)) {
        createMigratedStore(
            context = androidApplication(),
            key = MOVIES_PREFERENCES,
        )
    }

    single<DataStore<Preferences>>(named(SHOWS_PREFERENCES)) {
        createMigratedStore(
            context = androidApplication(),
            key = SHOWS_PREFERENCES,
        )
    }

    single {
        SearchPeopleLocalSource(
            dataStore = get(named(SEARCH_PREFERENCES)),
        )
    }

    single {
        PopularSearchLocalSource(
            dataStore = get(named(SEARCH_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(SEARCH_PREFERENCES)) {
        createMigratedStore(
            context = androidApplication(),
            key = SEARCH_PREFERENCES,
        )
    }

    single {
        TodaySeenLocalSource(
            dataStore = get(named(TODAY_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(TODAY_PREFERENCES)) {
        createStore(
            context = androidApplication(),
            name = TODAY_PREFERENCES,
        )
    }

    single {
        GettingStartedLocalSource(
            dataStore = get(named(GETTING_STARTED_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(GETTING_STARTED_PREFERENCES)) {
        createStore(
            context = androidApplication(),
            name = GETTING_STARTED_PREFERENCES,
        )
    }

    single {
        PushTokenLocalSource(
            dataStore = get(named(PUSH_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(PUSH_PREFERENCES)) {
        createStore(
            context = androidApplication(),
            name = PUSH_PREFERENCES,
        )
    }

    single {
        MediaModeLocalSource(
            dataStore = get(named(MEDIA_MODE_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(MEDIA_MODE_PREFERENCES)) {
        createStore(
            context = androidApplication(),
            name = MEDIA_MODE_PREFERENCES,
        )
    }

    single {
        PosterLanguagesLocalSource(
            dataStore = get(named(POSTER_LANGUAGES_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(POSTER_LANGUAGES_PREFERENCES)) {
        createCacheStore(
            context = androidApplication(),
            name = POSTER_LANGUAGES_PREFERENCES,
        )
    }

    single {
        LocalizedTitlesLocalSource(
            dataStore = get(named(LOCALIZED_TITLES_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(LOCALIZED_TITLES_PREFERENCES)) {
        createCacheStore(
            context = androidApplication(),
            name = LOCALIZED_TITLES_PREFERENCES,
        )
    }

    single {
        PortraitTokenLocalSource(
            dataStore = get(named(PORTRAIT_TOKEN_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(PORTRAIT_TOKEN_PREFERENCES)) {
        createCacheStore(
            context = androidApplication(),
            name = PORTRAIT_TOKEN_PREFERENCES,
        )
    }

    single {
        SmartListTemplatesLocalSource(
            dataStore = get(named(SMART_LIST_TEMPLATES_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(SMART_LIST_TEMPLATES_PREFERENCES)) {
        createCacheStore(
            context = androidApplication(),
            name = SMART_LIST_TEMPLATES_PREFERENCES,
        )
    }

    single {
        AnticipatedRecommendationsLocalSource(
            dataStore = get(named(ANTICIPATED_RECOMMENDATIONS_PREFERENCES)),
        )
    }

    single<DataStore<Preferences>>(named(ANTICIPATED_RECOMMENDATIONS_PREFERENCES)) {
        createCacheStore(
            context = androidApplication(),
            name = ANTICIPATED_RECOMMENDATIONS_PREFERENCES,
        )
    }
}

// Rebuildable from the network, so it lives in the cache dir and the system may clear it.
private fun createCacheStore(
    context: Context,
    name: String,
): DataStore<Preferences> {
    return PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler(
            produceNewData = { emptyPreferences() },
        ),
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { File(context.cacheDir, "$name.preferences_pb") },
    )
}

private fun createStore(
    context: Context,
    name: String,
): DataStore<Preferences> {
    return PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler(
            produceNewData = { emptyPreferences() },
        ),
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { context.preferencesDataStoreFile(name) },
    )
}
