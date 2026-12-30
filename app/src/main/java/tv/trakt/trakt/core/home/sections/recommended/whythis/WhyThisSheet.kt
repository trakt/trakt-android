@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.home.sections.recommended.whythis

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.model.recommended.RecommendedItem
import tv.trakt.trakt.core.people.follow.ui.LocalOpenCastCrew
import tv.trakt.trakt.core.people.follow.ui.showFollowPersonMessage
import tv.trakt.trakt.ui.components.TraktBottomSheet
import kotlin.random.Random.Default.nextInt

@Composable
internal fun WhyThisSheet(
    state: SheetState = rememberBottomSheetState(
        initialValue = Hidden,
        enabledValues = setOf(Hidden, Expanded),
    ),
    item: RecommendedItem?,
    onVipClick: () -> Unit,
    onFollowError: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetScope = rememberCoroutineScope()
    val snackbar = LocalSnackbarState.current
    val resources = LocalResources.current
    val openCastCrew = LocalOpenCastCrew.current
    val viewModelKey = remember(item) { nextInt().toString() }

    if (item != null) {
        TraktBottomSheet(
            sheetState = state,
            onDismiss = onDismiss,
        ) {
            val viewModel: WhyThisViewModel = koinViewModel(
                key = viewModelKey,
                parameters = { parametersOf(item) },
            )
            val viewState by viewModel.state.collectAsStateWithLifecycle()

            LaunchedEffect(viewModel) {
                viewModel.followMessages.filter { it.isError }.collect { message ->
                    sheetScope.launch {
                        state.hide()
                        onDismiss()
                        onFollowError()
                        snackbar.showFollowPersonMessage(
                            message = message,
                            resources = resources,
                            onOpenCastCrew = openCastCrew,
                        )
                    }
                }
            }

            WhyThisView(
                title = item.title,
                state = viewState,
                onVipSeen = viewModel::logUpsellSeen,
                onFollowClick = viewModel::setFollowed,
                onVipClick = {
                    sheetScope
                        .launch { state.hide() }
                        .invokeOnCompletion {
                            if (!state.isVisible) {
                                onDismiss()
                                onVipClick()
                            }
                        }
                },
            )
        }
    }
}
