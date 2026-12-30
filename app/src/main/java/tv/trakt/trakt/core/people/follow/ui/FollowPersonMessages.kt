package tv.trakt.trakt.core.people.follow.ui

import android.content.res.Resources
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalResources
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.core.people.follow.model.FollowPersonMessage
import tv.trakt.trakt.core.people.follow.model.FollowPersonMessage.FollowFailed
import tv.trakt.trakt.core.people.follow.model.FollowPersonMessage.Followed
import tv.trakt.trakt.core.people.follow.model.FollowPersonMessage.HideFailed
import tv.trakt.trakt.core.people.follow.model.FollowPersonMessage.LimitReached
import tv.trakt.trakt.core.people.follow.model.FollowPersonMessage.Unfollowed
import tv.trakt.trakt.resources.R

internal val LocalOpenCastCrew = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
internal fun FollowPersonMessages(messages: Flow<FollowPersonMessage>) {
    val snackbar = LocalSnackbarState.current
    val resources = LocalResources.current
    val openCastCrew = LocalOpenCastCrew.current

    LaunchedEffect(messages) {
        messages.collectLatest { message ->
            snackbar.showFollowPersonMessage(
                message = message,
                resources = resources,
                onOpenCastCrew = openCastCrew,
            )
        }
    }
}

internal suspend fun SnackbarHostState.showFollowPersonMessage(
    message: FollowPersonMessage,
    resources: Resources,
    onOpenCastCrew: () -> Unit,
) {
    val textRes = when (message) {
        is Followed -> R.string.text_info_following
        is Unfollowed -> R.string.text_info_not_following
        is LimitReached -> R.string.error_text_follow_person_limit
        is FollowFailed -> R.string.error_text_follow_person_failed
        is HideFailed -> R.string.error_text_hide_person_failed
    }

    val result = showSnackbar(
        message = resources.getString(textRes, message.name.removeSuffix(".")),
        actionLabel = when (message) {
            is LimitReached -> resources.getString(R.string.button_text_follow_person_limit)
            is Followed, is Unfollowed, is FollowFailed, is HideFailed -> null
        },
        duration = if (message.isError) SnackbarDuration.Long else SnackbarDuration.Short,
    )

    if (result == SnackbarResult.ActionPerformed) {
        onOpenCastCrew()
    }
}
