package tv.trakt.trakt.helpers.collapsing.model

internal enum class CollapsingKey(
    val preferenceKey: String,
) {
    // Home Screen
    HomeMediaUpNext("key_home_media_up_next"),
    HomeMediaStartWatching("key_home_media_start_watching"),
    HomeMediaUpcoming("key_home_media_personal"),
    HomeMediaHistory("key_home_media_history"),
    HomeMediaSocial("key_home_media_social"),

    HomeShowsUpNext("key_home_shows_up_next"),
    HomeShowsStartWatching("key_home_shows_start_watching"),
    HomeShowsUpcoming("key_home_shows_personal"),
    HomeShowsHistory("key_home_shows_history"),
    HomeShowsSocial("key_home_shows_social"),

    HomeMoviesUpNext("key_home_movies_up_next"),
    HomeMoviesStartWatching("key_home_movies_start_watching"),
    HomeMoviesUpcoming("key_home_movies_personal"),
    HomeMoviesHistory("key_home_movies_history"),
    HomeMoviesSocial("key_home_movies_social"),

    // Discover Screen
    DiscoverMediaTrending("key_discover_media_trending"),
    DiscoverMediaPopular("key_discover_media_popular"),
    DiscoverMediaAnticipated("key_discover_media_anticipated"),
    DiscoverMediaRecommended("key_discover_media_recommended"),
    DiscoverMediaReleases("key_discover_media_releases"),

    DiscoverShowsTrending("key_discover_shows_trending"),
    DiscoverShowsPopular("key_discover_shows_popular"),
    DiscoverShowsAnticipated("key_discover_shows_anticipated"),
    DiscoverShowsRecommended("key_discover_shows_recommended"),
    DiscoverShowsReleases("key_discover_shows_releases"),

    DiscoverMoviesTrending("key_discover_movies_trending"),
    DiscoverMoviesPopular("key_discover_movies_popular"),
    DiscoverMoviesAnticipated("key_discover_movies_anticipated"),
    DiscoverMoviesRecommended("key_discover_movies_recommended"),
    DiscoverMoviesReleases("key_discover_movies_releases"),

    // Lists Screen
    ListsMediaWatchlist("key_lists_media_watchlist"),
    ListsShowsWatchlist("key_lists_shows_watchlist"),
    ListsMoviesWatchlist("key_lists_movies_watchlist"),

    ListsMediaPersonal("key_lists_media_personal"),
    ListsShowsPersonal("key_lists_shows_personal"),
    ListsMoviesPersonal("key_lists_movies_personal"),

    ListsMediaLiked("key_lists_media_liked"),
    ListsShowsLiked("key_lists_shows_liked"),
    ListsMoviesLiked("key_lists_movies_liked"),

    ListsMediaCollaborations("key_lists_media_collaborations"),
    ListsShowsCollaborations("key_lists_shows_collaborations"),
    ListsMoviesCollaborations("key_lists_movies_collaborations"),

    ListsSmartTemplates("key_lists_smart_templates"),

    // Cast & Crew Screen
    ProfileCastCrew("key_profile_cast_crew"),
    CastCrewSuggested("key_cast_crew_suggested"),

    // Movie Details Screen
    MovieWhereToWatch("key_movie_where_to_watch"),
    MovieSentiment("key_movie_sentiment"),
    MovieActors("key_movie_actors"),
    MovieExtras("key_movie_extras"),
    MovieRelated("key_movie_related"),
    MovieLists("key_movie_lists"),
    MovieComments("key_movie_comments"),
    MovieTrivia("key_movie_trivia"),
    MovieSoundtrack("key_movie_soundtrack"),

    // Episode Details Screen
    EpisodeComments("key_episode_comments"),
    EpisodeActors("key_episode_actors"),
    EpisodeSeason("key_episode_season"),
    EpisodeRelated("key_episode_related"),

    // Show Details Screen
    ShowWhereToWatch("key_show_where_to_watch"),
    ShowSentiment("key_show_sentiment"),
    ShowComments("key_show_comments"),
    ShowActors("key_show_actors"),
    ShowSeasons("key_show_seasons"),
    ShowExtras("key_show_extras"),
    ShowRelated("key_show_related"),
    ShowLists("key_show_lists"),
    ShowTrivia("key_show_trivia"),
    ShowSoundtrack("key_show_soundtrack"),

    // Reality Check Screen
    RealityCheckRealStory("key_reality_check_real_story"),
    RealityCheckClaims("key_reality_check_claims"),
    RealityCheckPeople("key_reality_check_people"),
    RealityCheckTimeline("key_reality_check_timeline"),
    RealityCheckLeftOut("key_reality_check_left_out"),
    RealityCheckDisputes("key_reality_check_disputes"),

    // Profile Screen
    ProfileHistory("key_profile_history"),
    ProfileActivity("key_profile_activity"),
    ProfileFavorites("key_profile_favorites"),
    ProfileProgress("key_profile_progress"),
    ProfileLibrary("key_profile_library"),
    ProfileSocial("key_profile_social"),
    ProfileScreenTime("key_profile_screen_time"),

    // User Profile Screen
    UserProfileHistory("key_user_profile_history"),
    UserProfileFavorites("key_user_profile_favorites"),
    UserProfileSocial("key_user_profile_social"),
    UserProfileLists("key_user_profile_lists"),
}
