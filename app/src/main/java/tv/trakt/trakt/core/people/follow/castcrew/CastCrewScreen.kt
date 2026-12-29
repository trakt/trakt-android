@file:OptIn(ExperimentalMaterial3Api::class)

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.people.SuggestedPeople
import tv.trakt.trakt.common.model.people.SuggestedPeople.Suggestion
import tv.trakt.trakt.common.model.recommended.RecommendedPerson.Role
import tv.trakt.trakt.core.people.follow.followed.FollowedPeopleState
import tv.trakt.trakt.core.people.follow.followed.FollowedPeopleViewModel
import tv.trakt.trakt.core.people.follow.model.FollowedPersonItem
import tv.trakt.trakt.core.people.follow.suggested.HidePersonSheet
import tv.trakt.trakt.core.people.follow.suggested.PeopleSkeletonRow
import tv.trakt.trakt.core.people.follow.suggested.SuggestedPeopleRow
import tv.trakt.trakt.core.people.follow.suggested.SuggestedPeopleState
import tv.trakt.trakt.core.people.follow.suggested.SuggestedPeopleViewModel
import tv.trakt.trakt.core.people.follow.suggested.suggestedPeopleGrid
import tv.trakt.trakt.core.people.follow.ui.FollowPersonMessages
import tv.trakt.trakt.core.people.follow.ui.PeopleGridRow
import tv.trakt.trakt.core.people.follow.ui.PeopleLoadFailureView
import tv.trakt.trakt.core.people.follow.ui.PersonFollowCard
import tv.trakt.trakt.core.people.follow.ui.context.PersonContextSheet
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
    var contextPerson by remember { mutableStateOf<Person?>(null) }
    var hideSuggestion by remember { mutableStateOf<Suggestion?>(null) }

    // Following somebody from the grid must not turn it into a row under the user's finger.
    var keepSuggestedGrid by rememberSaveable { mutableStateOf(false) }
    val showSuggestedGrid = keepSuggestedGrid || state.isFollowingNobody
    LaunchedEffect(showSuggestedGrid) {
        keepSuggestedGrid = showSuggestedGrid
    }

    val suggestedTitle = stringResource(R.string.list_title_cast_crew_suggested)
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
                        .padding(bottom = TraktTheme.spacing.mainRowHeaderSpace)
                        .onClick { onBackClick() },
                )
            }

            when {
                !state.enabled || state.isExpectingSuggestions -> {
                    Unit
                }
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
                    Unit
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
                            onMoreClick = { contextPerson = it },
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

            when {
                !state.enabled || !suggestedState.enabled -> {
                    Unit
                }

                !state.loading.isDone && !state.isExpectingSuggestions -> {
                    Unit
                }

                showSuggestedGrid || state.isExpectingSuggestions -> {
                    suggestedPeopleGrid(
                        title = suggestedTitle,
                        state = when {
                            state.loading.isDone -> suggestedState
                            else -> SuggestedPeopleState(collapsed = suggestedState.collapsed)
                        },
                        columns = gridColumns,
                        contentPadding = sectionPadding,
                        onPersonClick = onPersonClick,
                        onFollowClick = onSuggestedFollowClick,
                        onHideClick = onSuggestedHideClick,
                        onMoreClick = { hideSuggestion = it },
                        onRetryClick = onSuggestedRetryClick,
                        onCollapse = onSuggestedCollapse,
                    )
                }

                else -> {
                    item(key = "suggested") {
                        SuggestedPeopleRow(
                            title = suggestedTitle,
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

    PersonContextSheet(
        person = contextPerson,
        subtitle = contextPerson?.roleName().orEmpty(),
        actionText = stringResource(R.string.button_text_unfollow),
        actionIconRes = R.drawable.ic_person_remove,
        onActionClick = { onFollowClick(it, false) },
        onDismiss = { contextPerson = null },
    )

    HidePersonSheet(
        suggestion = hideSuggestion,
        onHideClick = { onSuggestedHideClick(it, true) },
        onDismiss = { hideSuggestion = null },
    )
}

@Composable
private fun TitleBar(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = modifier
            .heightIn(min = TraktTheme.size.titleBarHeight)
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
            subtitle = stringResource(R.string.list_placeholder_cast_crew_following),
            maxSubtitleLines = 2,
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
    onMoreClick: (Person) -> Unit,
) {
    PeopleGridRow(
        items = people,
        columns = columns,
        modifier = modifier,
    ) { item, itemModifier ->
        val followed = item.id in state.followedIds
        val followLoading = item.id in state.followPendingIds

        PersonFollowCard(
            person = item.person,
            subtitle = item.person.roleName(),
            followed = followed,
            followLoading = followLoading,
            onClick = { onPersonClick(item.person) },
            onFollowClick = when {
                followed -> {
                    null
                }

                else -> {
                    { onFollowClick(item.person, it) }
                }
            },
            onMoreClick = when {
                followed && !followLoading -> {
                    { onMoreClick(item.person) }
                }

                else -> {
                    null
                }
            },
            modifier = itemModifier,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        CastCrewContent(
            state = FollowedPeopleState(
                enabled = true,
                followedIds = persistentSetOf(PreviewData.person1.ids.trakt),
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

@PreviewTraktLightDark
@Composable
private fun PreviewFollowingNobody() {
    TraktThemePreview {
        CastCrewContent(
            state = FollowedPeopleState(
                enabled = true,
                loading = Done,
            ),
            suggestedState = SuggestedPeopleState(
                enabled = true,
                suggested = SuggestedPeople(
                    source = SuggestedPeople.Source.Taste,
                    people = persistentListOf(
                        Suggestion(person = PreviewData.person1, role = Role.Acting, watchedCount = 7),
                        Suggestion(person = PreviewData.person2, role = Role.Directing, watchedCount = 1),
                    ),
                ),
                loading = Done,
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewLoadingSuggestions() {
    TraktThemePreview {
        CastCrewContent(
            state = FollowedPeopleState(enabled = true),
            suggestedState = SuggestedPeopleState(enabled = true),
        )
    }
}
