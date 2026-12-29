package tv.trakt.trakt.core.people.follow.followed

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.core.people.follow.model.FollowedPersonItem
import tv.trakt.trakt.core.people.follow.model.SuggestedPeopleSource
import tv.trakt.trakt.core.people.follow.suggested.SuggestedPeopleRow
import tv.trakt.trakt.core.people.follow.suggested.SuggestedPeopleState
import tv.trakt.trakt.core.people.follow.suggested.SuggestedPeopleViewModel
import tv.trakt.trakt.core.people.follow.ui.FollowPersonMessages
import tv.trakt.trakt.core.people.follow.ui.FollowedPersonPhotoSize
import tv.trakt.trakt.core.people.follow.ui.FollowedPersonView
import tv.trakt.trakt.core.people.follow.ui.FollowedPersonWidth
import tv.trakt.trakt.core.people.follow.ui.PeopleLoadFailureView
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.theme.TraktTheme

// Sized so the row keeps its height when the loaded cards replace the skeleton.
private val SkeletonNameTopSpace = 8.dp
private val SkeletonNameBottomSpace = 17.dp
private val SkeletonNameWidth = 56.dp
private val SkeletonNameHeight = 12.dp

@Composable
internal fun ProfileCastCrewView(
    viewModel: FollowedPeopleViewModel,
    modifier: Modifier = Modifier,
    headerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onPersonClick: (Person) -> Unit,
    onMoreClick: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (!state.enabled) {
        return
    }

    var suggestionsVisible by remember { mutableStateOf(false) }

    LaunchedEffect(state.isFollowingNobody) {
        if (state.isFollowingNobody) {
            suggestionsVisible = true
        }
    }

    if (suggestionsVisible || state.isFollowingNobody) {
        ProfileSuggestedPeopleView(
            headerPadding = headerPadding,
            contentPadding = contentPadding,
            onPersonClick = onPersonClick,
            onMoreClick = onMoreClick,
            modifier = modifier,
        )
    } else if (state.isExpectingSuggestions) {
        SuggestedPeopleRow(
            title = stringResource(R.string.list_title_cast_crew),
            subtitle = stringResource(R.string.list_title_cast_crew_suggested),
            state = SuggestedPeopleState(
                enabled = true,
                collapsed = state.collapsed,
            ),
            headerPadding = headerPadding,
            contentPadding = contentPadding,
            onCollapse = viewModel::setCollapsed,
            onMoreClick = onMoreClick,
            modifier = modifier,
        )
    } else {
        FollowedPeopleRow(
            state = state,
            headerPadding = headerPadding,
            contentPadding = contentPadding,
            onPersonClick = onPersonClick,
            onRetryClick = viewModel::loadData,
            onCollapse = viewModel::setCollapsed,
            onMoreClick = onMoreClick,
            modifier = modifier,
        )
    }
}

@Composable
private fun ProfileSuggestedPeopleView(
    headerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onPersonClick: (Person) -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: SuggestedPeopleViewModel = koinViewModel(
        parameters = { parametersOf(SuggestedPeopleSource.Profile) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.onScreenShown()
    }

    FollowPersonMessages(viewModel.messages)

    SuggestedPeopleRow(
        title = stringResource(R.string.list_title_cast_crew),
        subtitle = stringResource(R.string.list_title_cast_crew_suggested),
        state = state,
        headerPadding = headerPadding,
        contentPadding = contentPadding,
        onPersonClick = onPersonClick,
        onFollowClick = viewModel::setFollowed,
        onHideClick = viewModel::setHidden,
        onRetryClick = viewModel::loadData,
        onCollapse = viewModel::setCollapsed,
        onMoreClick = onMoreClick,
        modifier = modifier,
    )
}

@Composable
private fun FollowedPeopleRow(
    state: FollowedPeopleState,
    modifier: Modifier = Modifier,
    headerPadding: PaddingValues = PaddingValues(),
    contentPadding: PaddingValues = PaddingValues(),
    onPersonClick: (Person) -> Unit = {},
    onRetryClick: () -> Unit = {},
    onCollapse: (collapsed: Boolean) -> Unit = {},
    onMoreClick: () -> Unit = {},
) {
    var animateCollapse by rememberSaveable { mutableStateOf(false) }

    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.mainRowHeaderSpace),
        modifier = modifier
            .animateContentSize(
                animationSpec = if (animateCollapse) spring() else snap(),
            ),
    ) {
        TraktSectionHeader(
            title = stringResource(R.string.list_title_cast_crew),
            subtitle = stringResource(R.string.button_text_following),
            collapsed = state.collapsed,
            onCollapseClick = {
                animateCollapse = true
                onCollapse(!state.collapsed)
            },
            modifier = Modifier
                .padding(headerPadding)
                .onClick { onMoreClick() },
        )

        if (!state.collapsed) {
            Crossfade(
                targetState = !state.loading.isDone,
                animationSpec = tween(200),
            ) { loading ->
                when {
                    loading -> {
                        FollowedPeopleSkeleton(contentPadding = contentPadding)
                    }
                    state.error != null -> {
                        PeopleLoadFailureView(
                            message = stringResource(R.string.list_placeholder_cast_crew_failed),
                            onRetryClick = onRetryClick,
                            modifier = Modifier.padding(contentPadding),
                        )
                    }
                    else -> {
                        LazyRow(
                            horizontalArrangement = spacedBy(TraktTheme.spacing.mainRowSpace),
                            contentPadding = contentPadding,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(
                                items = state.people,
                                key = { it.id.value },
                            ) { item ->
                                FollowedPersonView(
                                    item = item,
                                    onClick = { onPersonClick(item.person) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowedPeopleSkeleton(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainRowSpace),
        contentPadding = contentPadding,
        userScrollEnabled = false,
        modifier = modifier.fillMaxWidth(),
    ) {
        items(count = 10) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = spacedBy(SkeletonNameTopSpace),
                modifier = Modifier.width(FollowedPersonWidth),
            ) {
                Box(
                    modifier = Modifier
                        .size(FollowedPersonPhotoSize)
                        .background(TraktTheme.colors.skeletonContainer, CircleShape),
                )
                Box(
                    modifier = Modifier
                        .padding(bottom = SkeletonNameBottomSpace)
                        .width(SkeletonNameWidth)
                        .height(SkeletonNameHeight)
                        .background(TraktTheme.colors.skeletonContainer, CircleShape),
                )
            }
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        FollowedPeopleRow(
            state = FollowedPeopleState(
                enabled = true,
                people = persistentListOf(
                    FollowedPersonItem(person = PreviewData.person1, nextTitle = null),
                    FollowedPersonItem(person = PreviewData.person2, nextTitle = null),
                ),
                loading = Done,
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewLoading() {
    TraktThemePreview {
        FollowedPeopleRow(
            state = FollowedPeopleState(
                enabled = true,
                loading = Loading,
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewError() {
    TraktThemePreview {
        FollowedPeopleRow(
            state = FollowedPeopleState(
                enabled = true,
                loading = Done,
                error = Exception(),
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewCollapsed() {
    TraktThemePreview {
        FollowedPeopleRow(
            state = FollowedPeopleState(
                enabled = true,
                collapsed = true,
                loading = Done,
            ),
        )
    }
}
