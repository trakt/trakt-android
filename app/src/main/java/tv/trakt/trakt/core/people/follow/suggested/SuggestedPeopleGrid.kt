package tv.trakt.trakt.core.people.follow.suggested

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.people.SuggestedPeople.Suggestion
import tv.trakt.trakt.core.people.follow.ui.PeopleGridRow
import tv.trakt.trakt.core.people.follow.ui.PeopleLoadFailureView
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.mediacards.skeletons.VerticalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

private const val SKELETON_ROWS = 3

internal fun LazyListScope.suggestedPeopleGrid(
    title: String,
    state: SuggestedPeopleState,
    columns: Int,
    contentPadding: PaddingValues,
    onPersonClick: (Person) -> Unit,
    onFollowClick: (Person, followed: Boolean) -> Unit,
    onHideClick: (Person, hidden: Boolean) -> Unit,
    onMoreClick: (Suggestion) -> Unit,
    onRetryClick: () -> Unit,
    onCollapse: (collapsed: Boolean) -> Unit,
) {
    item(key = "suggested_header") {
        SuggestedPeopleHeader(
            title = title,
            state = state,
            onCollapseClick = { onCollapse(!state.collapsed) },
            modifier = Modifier
                .padding(contentPadding)
                .padding(bottom = TraktTheme.spacing.mainRowHeaderSpace),
        )
    }

    when {
        state.collapsed -> {
            Unit
        }

        state.suggested != null -> {
            items(
                items = state.suggested.people.chunked(columns),
                key = { row -> "suggested_${row.first().id.value}" },
            ) { row ->
                PeopleGridRow(
                    items = row,
                    columns = columns,
                    modifier = Modifier
                        .padding(contentPadding)
                        .padding(bottom = TraktTheme.spacing.mainGridVerticalSpace),
                ) { suggestion, itemModifier ->
                    SuggestedPersonCard(
                        suggestion = suggestion,
                        state = state,
                        onPersonClick = onPersonClick,
                        onFollowClick = onFollowClick,
                        onHideClick = onHideClick,
                        onMoreClick = onMoreClick,
                        modifier = itemModifier,
                    )
                }
            }
        }

        state.error != null -> {
            item(key = "suggested_error") {
                PeopleLoadFailureView(
                    message = stringResource(R.string.list_placeholder_cast_crew_suggestions_failed),
                    onRetryClick = onRetryClick,
                    modifier = Modifier.padding(contentPadding),
                )
            }
        }

        else -> {
            items(
                count = SKELETON_ROWS,
                key = { "suggested_skeleton_$it" },
            ) {
                PeopleGridRow(
                    items = List(columns) { it },
                    columns = columns,
                    modifier = Modifier
                        .padding(contentPadding)
                        .padding(bottom = TraktTheme.spacing.mainGridVerticalSpace),
                ) { _, itemModifier ->
                    VerticalMediaSkeletonCard(
                        width = Dp.Infinity,
                        chipRatio = 0.66F,
                        secondaryChip = true,
                        modifier = itemModifier,
                    )
                }
            }
        }
    }
}
