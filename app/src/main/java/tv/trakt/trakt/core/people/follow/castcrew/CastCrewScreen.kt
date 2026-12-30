package tv.trakt.trakt.core.people.follow.castcrew

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.core.people.follow.followed.FollowedPeopleState
import tv.trakt.trakt.core.people.follow.followed.FollowedPeopleViewModel
import tv.trakt.trakt.core.people.follow.model.FollowedPersonItem
import tv.trakt.trakt.core.people.follow.suggested.PeopleSkeletonRow
import tv.trakt.trakt.core.people.follow.suggested.SuggestedPeopleRow
import tv.trakt.trakt.core.people.follow.suggested.SuggestedPeopleState
import tv.trakt.trakt.core.people.follow.suggested.SuggestedPeopleViewModel
import tv.trakt.trakt.core.people.follow.ui.FollowPersonMessages
import tv.trakt.trakt.core.people.follow.ui.PeopleLoadFailureView
import tv.trakt.trakt.core.people.follow.ui.PersonFollowCard
import tv.trakt.trakt.core.people.follow.ui.roleName
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.backdropimage.ScrollableBackdropImage
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun CastCrewScreen(
    viewModel: FollowedPeopleViewModel,
    suggestedViewModel: SuggestedPeopleViewModel,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
    onNavigateToPerson: (Person) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val suggestedState by suggestedViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.logScreenView()
        suggestedViewModel.onScreenShown()
    }

    FollowPersonMessages(viewModel.messages)
    FollowPersonMessages(suggestedViewModel.messages)

    CastCrewContent(
        state = state,
        suggestedState = suggestedState,
        modifier = modifier,
        onBackClick = onNavigateBack,
        onPersonClick = onNavigateToPerson,
        onFollowClick = viewModel::setFollowed,
        onRetryClick = viewModel::loadData,
        onSuggestedFollowClick = suggestedViewModel::setFollowed,
        onSuggestedHideClick = suggestedViewModel::setHidden,
        onSuggestedRetryClick = suggestedViewModel::loadData,
        onSuggestedCollapse = suggestedViewModel::setCollapsed,
    )
}

@Composable
private fun CastCrewContent(
    state: FollowedPeopleState,
    suggestedState: SuggestedPeopleState,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onPersonClick: (Person) -> Unit = {},
    onFollowClick: (Person, followed: Boolean) -> Unit = { _, _ -> },
    onRetryClick: () -> Unit = {},
    onSuggestedFollowClick: (Person, followed: Boolean) -> Unit = { _, _ -> },
    onSuggestedHideClick: (Person, hidden: Boolean) -> Unit = { _, _ -> },
    onSuggestedRetryClick: () -> Unit = {},
    onSuggestedCollapse: (collapsed: Boolean) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val gridColumns = TraktTheme.size.mainGridColumns
    val sectionSpace = TraktTheme.spacing.mainSectionVerticalSpace
    val sectionPadding = PaddingValues(horizontal = TraktTheme.spacing.mainPageHorizontalSpace)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary),
    ) {
        ScrollableBackdropImage(
            scrollState = listState,
        )

        LazyColumn(
            state = listState,
            overscrollEffect = null,
            contentPadding = PaddingValues(
                top = WindowInsets.statusBars.asPaddingValues()
                    .calculateTopPadding(),
                bottom = WindowInsets.navigationBars.asPaddingValues()
                    .calculateBottomPadding()
                    .plus(TraktTheme.size.navigationBarHeight * 2),
            ),
        ) {
            item(key = "title") {
                TitleBar(
                    modifier = Modifier
                        .padding(sectionPadding)
                        .onClick { onBackClick() },
                )
            }

            when {
                !state.loading.isDone -> {
                    item(key = "loading") {
                        Section(
                            title = stringResource(R.string.button_text_following),
                            headerPadding = sectionPadding,
                            modifier = Modifier.padding(bottom = sectionSpace),
                        ) {
                            PeopleSkeletonRow(contentPadding = sectionPadding)
                        }
                    }
                }
                state.error != null -> {
                    item(key = "error") {
                        PeopleLoadFailureView(
                            message = stringResource(R.string.list_placeholder_cast_crew_failed),
                            onRetryClick = onRetryClick,
                            modifier = Modifier
                                .padding(sectionPadding)
                                .padding(bottom = sectionSpace),
                        )
                    }
                }
                state.people.isEmpty() -> {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.list_placeholder_cast_crew_following),
                            style = TraktTheme.typography.paragraphSmaller,
                            color = TraktTheme.colors.textSecondary,
                            modifier = Modifier
                                .padding(sectionPadding)
                                .padding(bottom = sectionSpace),
                        )
                    }
                }
                else -> {
                    item(key = "following_header") {
                        TraktHeader(
                            title = stringResource(R.string.button_text_following),
                            modifier = Modifier
                                .padding(sectionPadding)
                                .padding(bottom = TraktTheme.spacing.mainRowHeaderSpace),
                        )
                    }

                    items(
                        items = state.people.chunked(gridColumns),
                        key = { row -> "following_${row.first().id.value}" },
                    ) { row ->
                        FollowingGridRow(
                            people = row,
                            columns = gridColumns,
                            state = state,
                            onPersonClick = onPersonClick,
                            onFollowClick = onFollowClick,
                            modifier = Modifier
                                .padding(sectionPadding)
                                .padding(bottom = TraktTheme.spacing.mainGridVerticalSpace),
                        )
                    }

                    item(key = "following_footer") {
                        Spacer(
                            modifier = Modifier.height(sectionSpace - TraktTheme.spacing.mainGridVerticalSpace),
                        )
                    }
                }
            }

            if (suggestedState.enabled && state.loading.isDone) {
                item(key = "suggested") {
                    SuggestedPeopleRow(
                        title = stringResource(R.string.list_title_cast_crew_suggested),
                        state = suggestedState,
                        headerPadding = sectionPadding,
                        contentPadding = sectionPadding,
                        onPersonClick = onPersonClick,
                        onFollowClick = onSuggestedFollowClick,
                        onHideClick = onSuggestedHideClick,
                        onRetryClick = onSuggestedRetryClick,
                        onCollapse = onSuggestedCollapse,
                    )
                }
            }
        }
    }
}

@Composable
private fun TitleBar(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = modifier
            .height(TraktTheme.size.titleBarHeight)
            .graphicsLayer {
                translationX = -2.dp.toPx()
            },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back_arrow),
            tint = TraktTheme.colors.textPrimary,
            contentDescription = null,
        )
        TraktHeader(
            title = stringResource(R.string.list_title_cast_crew),
        )
    }
}

@Composable
private fun Section(
    title: String,
    headerPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.mainRowHeaderSpace),
        modifier = modifier,
    ) {
        TraktHeader(
            title = title,
            modifier = Modifier.padding(headerPadding),
        )
        content()
    }
}

@Composable
private fun FollowingGridRow(
    people: List<FollowedPersonItem>,
    columns: Int,
    state: FollowedPeopleState,
    modifier: Modifier = Modifier,
    onPersonClick: (Person) -> Unit,
    onFollowClick: (Person, Boolean) -> Unit,
) {
    Row(
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainGridHorizontalSpace),
        modifier = modifier.fillMaxWidth(),
    ) {
        people.forEach { item ->
            PersonFollowCard(
                person = item.person,
                subtitle = item.person.roleName(),
                followed = item.id in state.followedIds,
                onClick = { onPersonClick(item.person) },
                onFollowClick = { onFollowClick(item.person, it) },
                modifier = Modifier.weight(1F),
            )
        }
        repeat(columns - people.size) {
            Spacer(modifier = Modifier.weight(1F))
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        CastCrewContent(
            state = FollowedPeopleState(
                enabled = true,
                people = persistentListOf(
                    FollowedPersonItem(person = PreviewData.person1, nextTitle = null),
                    FollowedPersonItem(person = PreviewData.person2, nextTitle = null),
                ),
                loading = Done,
            ),
            suggestedState = SuggestedPeopleState(),
        )
    }
}
