package tv.trakt.trakt.core.main

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalResources
import androidx.navigation.NavHostController
import com.jakewharton.processphoenix.ProcessPhoenix
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.core.lists.usecases.ListItemLimitException
import tv.trakt.trakt.common.core.lists.usecases.toUserMessage
import tv.trakt.trakt.common.helpers.LaunchedUpdateEffect
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.HTTP_ERROR_TRAKT_VIP_LIMIT
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.core.auth.model.AuthorizationException
import tv.trakt.trakt.core.billing.model.VipUpsellSource
import tv.trakt.trakt.core.billing.navigation.navigateToBilling
import tv.trakt.trakt.core.home.navigation.HomeDestination
import tv.trakt.trakt.core.main.navigation.navigateToMainDestination
import tv.trakt.trakt.core.offline.model.OfflineQueuedException
import tv.trakt.trakt.core.offline.model.OfflineSyncResult
import tv.trakt.trakt.core.offline.toMessage
import tv.trakt.trakt.core.ratings.data.work.PostRatingException
import tv.trakt.trakt.resources.R

@Composable
internal fun LaunchedMainEffects(
    state: MainState,
    offlineSyncResult: OfflineSyncResult?,
    navController: NavHostController,
    onClearLoadingUser: () -> Unit,
    onClearPaywall: () -> Unit,
    onClearError: () -> Unit,
    onConsumeSyncResult: (OfflineSyncResult) -> Unit,
) {
    val localRes = LocalResources.current
    val localActivity = LocalActivity.current
    val localSnackbar = LocalSnackbarState.current

    LaunchedUpdateEffect(state.user) {
        when {
            state.user != null && state.userLoading == Done -> {
                onClearLoadingUser()
                localSnackbar.showSnackbar(
                    message = localRes.getString(R.string.text_info_signed_in),
                    duration = SnackbarDuration.Short,
                )
            }
            state.user == null -> {
                navController.navigateToMainDestination(HomeDestination)
                localSnackbar.showSnackbar(
                    message = localRes.getString(R.string.text_info_signed_out),
                    duration = SnackbarDuration.Short,
                )
            }
        }
    }

    LaunchedEffect(state.userVipStatus) {
        with(state.userVipStatus) {
            if (this == null || this.first == null || this.second == null) {
                return@LaunchedEffect
            }

            if (this.first == true && this.second == false) {
                localActivity?.let {
                    ProcessPhoenix.triggerRebirth(it)
                }
            }
        }
    }

    LaunchedEffect(state.paywall) {
        if (state.paywall == true) {
            navController.navigateToBilling(source = VipUpsellSource.Onboarding)
            onClearPaywall()
        }
    }

    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        when {
            error is AuthorizationException -> {
                localSnackbar.showSnackbar(
                    message = localRes.getString(R.string.error_text_unexpected_error_short),
                )
            }
            error is OfflineQueuedException -> {
                localSnackbar.showSnackbar(
                    message = localRes.getString(R.string.text_offline_queued_message),
                    duration = SnackbarDuration.Long,
                )
            }
            error is PostRatingException -> {
                localSnackbar.showSnackbar(
                    message = localRes.getString(R.string.error_text_rating_not_saved),
                    duration = SnackbarDuration.Long,
                )
            }
            error is ListItemLimitException -> {
                localSnackbar.showSnackbar(
                    message = error.toUserMessage(localRes),
                    duration = SnackbarDuration.Long,
                )
            }
            error.getHttpCode() == HTTP_ERROR_TRAKT_VIP_LIMIT -> {
                navController.navigateToBilling(
                    source = VipUpsellSource.VipLimit,
                )
            }
        }
        onClearError()
    }

    LaunchedEffect(offlineSyncResult) {
        val result = offlineSyncResult ?: return@LaunchedEffect
        localSnackbar.showSnackbar(
            message = result.toMessage(localRes),
            duration = SnackbarDuration.Long,
        )
        onConsumeSyncResult(result)
    }
}
