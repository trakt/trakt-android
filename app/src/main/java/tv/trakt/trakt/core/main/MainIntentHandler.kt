package tv.trakt.trakt.core.main

import android.content.Intent
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import timber.log.Timber
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.Config.webMonthReviewUrl
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.MediaType.Episode
import tv.trakt.trakt.common.model.MediaType.Movie
import tv.trakt.trakt.common.model.MediaType.Show
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.applinks.AppLinkEvent
import tv.trakt.trakt.core.applinks.model.AppLink
import tv.trakt.trakt.core.applinks.model.parseAppLink
import tv.trakt.trakt.core.calendar.model.CalendarSource.Personal
import tv.trakt.trakt.core.calendar.model.CalendarView.Weekly
import tv.trakt.trakt.core.calendar.navigation.navigateToCalendar
import tv.trakt.trakt.core.discover.navigation.navigateToDiscover
import tv.trakt.trakt.core.home.sections.upnext.features.all.navigation.navigateToAllUpNext
import tv.trakt.trakt.core.lists.features.details.navigation.navigateToListDetails
import tv.trakt.trakt.core.lists.navigation.navigateToLists
import tv.trakt.trakt.core.lists.sections.personal.features.all.navigation.navigateToPersonalList
import tv.trakt.trakt.core.notifications.data.work.INTENT_NOTIFICATION_EXTRAS
import tv.trakt.trakt.core.notifications.data.work.INTENT_NOTIFICATION_TRIVIA_EXTRAS
import tv.trakt.trakt.core.notifications.data.work.mir.INTENT_NOTIFICATION_MONTH_REVIEW_EXTRAS
import tv.trakt.trakt.core.notifications.model.MonthReviewIntentExtras
import tv.trakt.trakt.core.notifications.model.NotificationIntentExtras
import tv.trakt.trakt.core.notifications.push.model.PUSH_EXTRA_PAYLOAD
import tv.trakt.trakt.core.notifications.push.model.PUSH_EXTRA_TYPE
import tv.trakt.trakt.core.notifications.push.model.parsePushNotificationLink
import tv.trakt.trakt.core.profile.navigation.navigateToProfile
import tv.trakt.trakt.core.search.navigation.SearchDestination
import tv.trakt.trakt.core.search.navigation.navigateToSearch
import tv.trakt.trakt.core.summary.episodes.navigation.navigateToEpisode
import tv.trakt.trakt.core.summary.movies.navigation.navigateToMovie
import tv.trakt.trakt.core.summary.people.navigation.navigateToPerson
import tv.trakt.trakt.core.summary.shows.navigation.navigateToShow
import tv.trakt.trakt.core.trivia.navigation.navigateToTrivia
import tv.trakt.trakt.core.userprofile.navigation.navigateToUserProfile
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.widgets.INTENT_WIDGET_TARGET_EXTRA
import tv.trakt.trakt.widgets.WidgetIntentTarget
import java.time.YearMonth

@Composable
internal fun LaunchedIntentHandler(
    intent: Intent?,
    newIntent: Intent?,
    navController: NavController,
    currentDestination: NavBackStackEntry?,
    searchState: MainSearchStateHolder,
    userLoaded: Boolean,
    onAppLink: (AppLink) -> Unit,
    onMonthReviewOpen: (YearMonth) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    var pendingSearchQuery by remember { mutableStateOf<String?>(null) }
    var pendingMonthReview by remember { mutableStateOf<MonthReviewIntentExtras?>(null) }

    LaunchedEffect(intent, newIntent) {
        val currentIntent = newIntent ?: intent

        val appLink = extractAppLink(currentIntent) ?: extractPushLink(currentIntent)
        if (appLink != null) {
            onAppLink(appLink)
            return@LaunchedEffect
        }

        val processTextQuery = extractProcessTextQuery(currentIntent)
        if (processTextQuery != null) {
            // Defer applying the query until the search destination is active,
            // so rememberSearchState's non-search reset can't clobber it.
            pendingSearchQuery = processTextQuery
            navController.navigateToSearch()
            return@LaunchedEffect
        }

        handleShortcutIntent(
            intent = intent,
            navController = navController,
            onRequestFocus = searchState.onRequestFocus,
        )

        handleNotificationIntent(
            intent = currentIntent,
            navController = navController,
            onMonthReview = { review ->
                pendingMonthReview = review
            },
        )

        handleWidgetIntent(
            intent = currentIntent,
            navController = navController,
        )
    }

    // The in-review link needs the user's slurm, which is not loaded yet on a cold start.
    LaunchedEffect(pendingMonthReview, userLoaded) {
        val review = pendingMonthReview ?: return@LaunchedEffect
        if (!userLoaded) return@LaunchedEffect

        pendingMonthReview = null
        uriHandler.openUri(
            webMonthReviewUrl(
                user = review.userSlug,
                month = review.month,
                year = review.year,
            ),
        )
        onMonthReviewOpen(YearMonth.of(review.year, review.month))
    }

    LaunchedEffect(currentDestination, pendingSearchQuery) {
        val query = pendingSearchQuery ?: return@LaunchedEffect
        val onSearch = currentDestination
            ?.destination
            ?.hasRoute(SearchDestination::class) == true

        if (onSearch) {
            searchState.onSearchQuery(query)
            searchState.onRequestFocus()
            pendingSearchQuery = null
        }
    }
}

@Composable
internal fun LaunchedAppLinkEvents(
    events: Flow<AppLinkEvent>,
    welcomeActive: Boolean,
    currentUserId: TraktId?,
    navController: NavController,
    onOpenComment: (Comment) -> Unit,
) {
    val localRes = LocalResources.current
    val localSnackbar = LocalSnackbarState.current
    val isWelcomeActive by rememberUpdatedState(welcomeActive)
    val userId by rememberUpdatedState(currentUserId)

    LaunchedEffect(Unit) {
        events.collect { event ->
            // Links can arrive on a cold start while the welcome screen still covers the NavHost.
            snapshotFlow { isWelcomeActive }.first { !it }

            when (event) {
                is AppLinkEvent.OpenShow -> {
                    navController.navigateToShow(event.showId)
                    event.comment?.let(onOpenComment)
                }
                is AppLinkEvent.OpenMovie -> {
                    navController.navigateToMovie(event.movieId)
                    event.comment?.let(onOpenComment)
                }
                is AppLinkEvent.OpenEpisode -> {
                    navController.navigateToEpisode(
                        showId = event.showId,
                        episodeId = event.episodeId,
                        episodeSeason = event.season,
                        episodeNumber = event.number,
                    )
                }
                is AppLinkEvent.OpenPerson -> {
                    navController.navigateToPerson(
                        personId = event.personId,
                        sourceMediaId = null,
                        backdropUrl = null,
                    )
                }
                is AppLinkEvent.OpenComment -> {
                    onOpenComment(event.comment)
                }
                is AppLinkEvent.OpenUser -> {
                    navController.navigateToUserProfile(
                        user = event.user,
                        currentUserId = userId,
                    )
                }
                is AppLinkEvent.OpenList -> {
                    navController.navigateToList(
                        list = event.list,
                        currentUserId = userId,
                    )
                }
                AppLinkEvent.NotFound -> {
                    localSnackbar.showSnackbar(
                        message = localRes.getString(R.string.error_text_imdb_link_not_found),
                        duration = SnackbarDuration.Short,
                    )
                }
                AppLinkEvent.Error -> {
                    localSnackbar.showSnackbar(
                        message = localRes.getString(R.string.error_text_unexpected_error_short),
                    )
                }
            }
        }
    }
}

private fun extractAppLink(intent: Intent?): AppLink? {
    if (intent == null || intent.action != Intent.ACTION_VIEW) {
        return null
    }

    val appLink = intent.data?.let(::parseAppLink) ?: return null
    intent.data = null

    return appLink
}

private fun extractPushLink(intent: Intent?): AppLink? {
    val type = intent?.getStringExtra(PUSH_EXTRA_TYPE) ?: return null
    val payload = intent.getStringExtra(PUSH_EXTRA_PAYLOAD)

    intent.removeExtra(PUSH_EXTRA_TYPE)
    intent.removeExtra(PUSH_EXTRA_PAYLOAD)

    return parsePushNotificationLink(type, payload)
}

private fun NavController.navigateToList(
    list: CustomList,
    currentUserId: TraktId?,
) {
    if (list.user.ids.trakt == currentUserId) {
        navigateToPersonalList(
            listId = list.ids.trakt.value,
            listTitle = list.name,
            listDescription = list.description,
            listPrivacy = list.privacy,
        )
        return
    }

    navigateToListDetails(
        list = list,
        mediaId = (-1).toTraktId(),
        mediaType = listOf(Show, Movie),
        mediaImage = null,
    )
}

private fun extractProcessTextQuery(intent: Intent?): String? {
    if (intent == null || intent.action != Intent.ACTION_PROCESS_TEXT) {
        return null
    }

    val text = intent
        .getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
        ?.toString()
        ?.trim()

    if (text.isNullOrBlank()) {
        return null
    }

    // Clear so recomposition / config change does not re-trigger the search.
    intent.removeExtra(Intent.EXTRA_PROCESS_TEXT)
    intent.action = null

    return text
}

private fun handleShortcutIntent(
    intent: Intent?,
    navController: NavController,
    onRequestFocus: () -> Unit = {},
) {
    Timber.d("Handling shortcut intent with extras: %s", intent?.extras)

    if (intent == null) {
        Timber.d("Intent is null, returning...")
        return
    }

    with(intent.extras ?: return) {
        when {
            containsKey("shortcutSearchExtra") -> {
                intent.removeExtra("shortcutSearchExtra")
                navController.navigateToSearch()
                onRequestFocus()
            }

            containsKey("shortcutDiscoverExtra") -> {
                intent.removeExtra("shortcutDiscoverExtra")
                navController.navigateToDiscover()
            }

            containsKey("shortcutListsExtra") -> {
                intent.removeExtra("shortcutListsExtra")
                navController.navigateToLists()
            }

            containsKey("shortcutProfileExtra") -> {
                intent.removeExtra("shortcutProfileExtra")
                navController.navigateToProfile()
            }
        }
    }
}

private fun handleWidgetIntent(
    intent: Intent?,
    navController: NavController,
) {
    if (intent == null) {
        return
    }

    val targetJson = intent.getStringExtra(INTENT_WIDGET_TARGET_EXTRA)
    if (targetJson.isNullOrBlank()) {
        return
    }

    intent.removeExtra(INTENT_WIDGET_TARGET_EXTRA)

    val target = runCatching {
        Json.decodeFromString<WidgetIntentTarget>(targetJson)
    }.getOrElse { error ->
        Timber.recordError(error)
        return
    }

    when (target) {
        is WidgetIntentTarget.Show -> {
            navController.navigateToShow(
                showId = target.showId.toTraktId(),
            )
        }

        is WidgetIntentTarget.Episode -> {
            navController.navigateToEpisode(
                showId = target.showId.toTraktId(),
                episodeId = target.episodeId.toTraktId(),
                episodeSeason = target.season,
                episodeNumber = target.number,
            )
        }

        is WidgetIntentTarget.Movie -> {
            navController.navigateToMovie(
                movieId = target.movieId.toTraktId(),
            )
        }

        is WidgetIntentTarget.Calendar -> {
            navController.navigateToCalendar(Weekly, Personal)
        }

        is WidgetIntentTarget.UpNext -> {
            navController.navigateToAllUpNext()
        }
    }
}

@Suppress("IntroduceWhenSubject")
private fun handleNotificationIntent(
    intent: Intent?,
    navController: NavController,
    onMonthReview: (MonthReviewIntentExtras) -> Unit,
) {
    val extras = intent?.extras
    Timber.d("Handling notification intent with extras: %s", intent?.extras)

    if (intent == null) {
        Timber.d("Intent is null, returning...")
        return
    }

    if (extras?.containsKey(INTENT_NOTIFICATION_TRIVIA_EXTRAS) == true) {
        val extrasJson = extras.getString(INTENT_NOTIFICATION_TRIVIA_EXTRAS)
        if (extrasJson.isNullOrBlank()) {
            return
        }

        val triviaExtras = Json.decodeFromString<NotificationIntentExtras>(extrasJson)
        if (triviaExtras.mediaId == -1) {
            return
        }

        navController.navigateToTrivia(
            mediaId = triviaExtras.mediaId.toTraktId(),
            mediaType = triviaExtras.mediaType,
            mediaImage = triviaExtras.mediaImage,
            mediaTitle = triviaExtras.mediaTitle,
            navSource = "check_in_notif",
        )
        return
    }

    if (extras?.containsKey(INTENT_NOTIFICATION_MONTH_REVIEW_EXTRAS) == true) {
        val extrasJson = extras.getString(INTENT_NOTIFICATION_MONTH_REVIEW_EXTRAS)
        if (extrasJson.isNullOrBlank()) {
            return
        }

        onMonthReview(Json.decodeFromString<MonthReviewIntentExtras>(extrasJson))
        return
    }

    if (extras?.containsKey(INTENT_NOTIFICATION_EXTRAS) == true) {
        val extrasJson = extras.getString(INTENT_NOTIFICATION_EXTRAS)
        if (extrasJson.isNullOrBlank()) {
            return
        }

        val extras = Json.decodeFromString<NotificationIntentExtras>(extrasJson)
        if (extras.mediaId == -1) {
            return
        }

        when {
            extras.mediaType == Episode -> {
                if (extras.extraId == null || extras.extraValue1 == null || extras.extraValue2 == null) {
                    return
                }
                navController.navigateToEpisode(
                    showId = extras.extraId.toTraktId(),
                    episodeId = extras.mediaId.toTraktId(),
                    episodeSeason = extras.extraValue1,
                    episodeNumber = extras.extraValue2,
                )
            }
            extras.mediaType == Movie -> {
                navController.navigateToMovie(
                    movieId = extras.mediaId.toTraktId(),
                )
            }
        }
    }
}
