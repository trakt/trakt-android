@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.core.people.follow.suggested

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.people.SuggestedPeople
import tv.trakt.trakt.common.model.people.SuggestedPeople.Suggestion
import tv.trakt.trakt.common.model.recommended.RecommendedPerson.Role
import tv.trakt.trakt.core.people.follow.ui.PeopleErrorView
import tv.trakt.trakt.core.people.follow.ui.PeopleLoadFailureView
import tv.trakt.trakt.core.people.follow.ui.PersonFollowCard
import tv.trakt.trakt.core.people.follow.ui.PersonFollowCardSkeleton
import tv.trakt.trakt.core.people.follow.ui.context.PersonContextSheet
import tv.trakt.trakt.core.people.follow.ui.roleName
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun SuggestedPeopleRow(
    title: String,
    state: SuggestedPeopleState,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerPadding: PaddingValues = PaddingValues(),
    contentPadding: PaddingValues = PaddingValues(),
    onPersonClick: (Person) -> Unit = {},
    onFollowClick: (Person, followed: Boolean) -> Unit = { _, _ -> },
    onHideClick: (Person, hidden: Boolean) -> Unit = { _, _ -> },
    onRetryClick: (() -> Unit)? = null,
    onCollapse: (collapsed: Boolean) -> Unit = {},
    onMoreClick: (() -> Unit)? = null,
) {
    var animateCollapse by rememberSaveable { mutableStateOf(false) }

    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.mainRowHeaderSpace),
        modifier = modifier
            .animateContentSize(
                animationSpec = if (animateCollapse) spring() else snap(),
            ),
    ) {
        SuggestedPeopleHeader(
            title = title,
            subtitle = subtitle,
            state = state,
            onCollapseClick = {
                animateCollapse = true
                onCollapse(!state.collapsed)
            },
            onMoreClick = onMoreClick,
            modifier = Modifier.padding(headerPadding),
        )

        if (!state.collapsed) {
            Crossfade(
                targetState = state.suggested == null && state.error == null,
                animationSpec = tween(200),
            ) { loading ->
                when {
                    loading -> {
                        PeopleSkeletonRow(contentPadding = contentPadding)
                    }
                    state.suggested != null -> {
                        SuggestedList(
                            state = state,
                            suggested = state.suggested,
                            contentPadding = contentPadding,
                            onPersonClick = onPersonClick,
                            onFollowClick = onFollowClick,
                            onHideClick = onHideClick,
                        )
                    }
                    onRetryClick != null -> {
                        PeopleLoadFailureView(
                            message = stringResource(R.string.list_placeholder_cast_crew_suggestions_failed),
                            onRetryClick = onRetryClick,
                            modifier = Modifier.padding(contentPadding),
                        )
                    }
                    else -> {
                        PeopleErrorView(
                            error = state.error,
                            modifier = Modifier.padding(contentPadding),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestedList(
    state: SuggestedPeopleState,
    suggested: SuggestedPeople,
    contentPadding: PaddingValues,
    onPersonClick: (Person) -> Unit,
    onFollowClick: (Person, Boolean) -> Unit,
    onHideClick: (Person, Boolean) -> Unit,
) {
    var contextSuggestion by remember { mutableStateOf<Suggestion?>(null) }

    LazyRow(
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainRowSpace),
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(
            items = suggested.people,
            key = { it.id.value },
        ) { suggestion ->
            SuggestedPersonCard(
                suggestion = suggestion,
                state = state,
                onPersonClick = onPersonClick,
                onFollowClick = onFollowClick,
                onHideClick = onHideClick,
                onMoreClick = { contextSuggestion = it },
                modifier = Modifier.width(TraktTheme.size.verticalMediaCardSize),
            )
        }
    }

    HidePersonSheet(
        suggestion = contextSuggestion,
        onHideClick = { onHideClick(it, true) },
        onDismiss = { contextSuggestion = null },
    )
}

@Composable
internal fun SuggestedPeopleHeader(
    title: String,
    state: SuggestedPeopleState,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onCollapseClick: () -> Unit = {},
    onMoreClick: (() -> Unit)? = null,
) {
    Column(
        verticalArrangement = spacedBy(TraktTheme.spacing.mainRowHeaderSpace),
        modifier = modifier,
    ) {
        TraktSectionHeader(
            title = when {
                state.isPopular -> stringResource(R.string.list_title_cast_crew_popular)
                else -> title
            },
            subtitle = subtitle.takeIf { !state.isPopular },
            chevron = onMoreClick != null,
            collapsed = state.collapsed,
            onCollapseClick = onCollapseClick,
            modifier = Modifier
                .onClick(enabled = onMoreClick != null) {
                    onMoreClick?.invoke()
                },
        )

        if (state.isPopular && !state.collapsed) {
            Text(
                text = stringResource(R.string.text_cast_crew_popular_hint),
                style = TraktTheme.typography.paragraphSmaller,
                color = TraktTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
internal fun SuggestedPersonCard(
    suggestion: Suggestion,
    state: SuggestedPeopleState,
    modifier: Modifier = Modifier,
    onPersonClick: (Person) -> Unit,
    onFollowClick: (Person, followed: Boolean) -> Unit,
    onHideClick: (Person, hidden: Boolean) -> Unit,
    onMoreClick: (Suggestion) -> Unit,
) {
    val followed = suggestion.id in state.followedIds
    val followLoading = suggestion.id in state.followPendingIds

    PersonFollowCard(
        person = suggestion.person,
        subtitle = suggestion.subtitle(),
        followed = followed,
        hidden = suggestion.id in state.hiddenIds,
        followLoading = followLoading,
        onClick = { onPersonClick(suggestion.person) },
        onFollowClick = { onFollowClick(suggestion.person, it) },
        onMoreClick = when {
            followed || followLoading -> {
                null
            }

            else -> {
                { onMoreClick(suggestion) }
            }
        },
        onUndoHideClick = { onHideClick(suggestion.person, false) },
        modifier = modifier,
    )
}

@Composable
internal fun HidePersonSheet(
    suggestion: Suggestion?,
    onHideClick: (Person) -> Unit,
    onDismiss: () -> Unit,
) {
    PersonContextSheet(
        person = suggestion?.person,
        subtitle = suggestion?.subtitle().orEmpty(),
        actionText = stringResource(R.string.button_text_hide_recommendation),
        actionIconRes = R.drawable.ic_eye_off,
        onActionClick = onHideClick,
        onDismiss = onDismiss,
    )
}

@Composable
private fun PeopleSkeletonRow(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainRowSpace),
        contentPadding = contentPadding,
        userScrollEnabled = false,
        modifier = modifier.fillMaxWidth(),
    ) {
        items(count = 6) {
            PersonFollowCardSkeleton(
                modifier = Modifier.width(TraktTheme.size.verticalMediaCardSize),
            )
        }
    }
}

@Composable
private fun Suggestion.subtitle(): String {
    return when (watchedCount) {
        0 -> {
            when (role) {
                Role.Acting -> stringResource(R.string.translated_value_position_acting)
                Role.Directing -> stringResource(R.string.translated_value_position_directing)
                Role.Making -> stringResource(R.string.translated_value_position_creator)
                null -> person.roleName()
            }
        }
        1 -> {
            stringResource(R.string.text_person_watched_titles_one, watchedCount)
        }
        else -> {
            stringResource(R.string.text_person_watched_titles_other, watchedCount)
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        SuggestedPeopleRow(
            title = stringResource(R.string.list_title_cast_crew),
            subtitle = stringResource(R.string.list_title_cast_crew_suggested),
            state = SuggestedPeopleState(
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
            onMoreClick = {},
        )
    }
}
