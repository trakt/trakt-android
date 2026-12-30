@file:OptIn(ExperimentalFoundationApi::class)
@file:Suppress("FunctionName")

package tv.trakt.trakt.core.summary.ui.people

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.CastPerson
import tv.trakt.trakt.common.model.CrewPerson
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.core.summary.people.model.PersonCreditsRole
import tv.trakt.trakt.core.summary.ui.views.CastPersonListItem
import tv.trakt.trakt.core.summary.ui.views.CrewPersonListItem
import tv.trakt.trakt.core.summary.ui.views.matchesQuery
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.EmptyListCard
import tv.trakt.trakt.ui.components.EmptyVerticalPanelHeight
import tv.trakt.trakt.ui.components.InputField
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.components.chips.FilterChip
import tv.trakt.trakt.ui.components.chips.FilterChipGroup
import tv.trakt.trakt.ui.components.mediacards.skeletons.PanelMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme

internal fun LazyListScope.PeopleSection(
    contentPadding: PaddingValues,
    cast: ImmutableList<CastPerson>,
    crew: ImmutableList<CrewPerson>,
    mode: PeopleMode,
    supporting: ImmutableList<CastPerson> = EmptyImmutableList,
    loading: Boolean,
    spoilerHidden: Boolean,
    searchState: TextFieldState,
    onModeClick: (PeopleMode) -> Unit,
    onPersonClick: (person: Person, role: PersonCreditsRole?) -> Unit,
    onSpoilerReveal: () -> Unit = {},
) {
    val hasOnlyCrew = !loading && cast.isEmpty() && supporting.isEmpty() && crew.isNotEmpty()
    val shownMode = if (hasOnlyCrew) PeopleMode.Crew else mode

    item(
        key = "people",
    ) {
        Column(
            verticalArrangement = spacedBy(12.dp),
            modifier = Modifier
                .padding(contentPadding)
                .padding(
                    top = 16.dp,
                    bottom = 12.dp,
                ),
        ) {
            TraktSectionHeader(
                title = stringResource(R.string.drawer_title_people),
                chevron = false,
                collapsable = false,
            )
            FilterChipGroup(
                paddingVertical = PaddingValues(bottom = 1.dp),
            ) {
                val options = PeopleMode.entries.filter {
                    when (it) {
                        PeopleMode.Cast -> !hasOnlyCrew
                        PeopleMode.Supporting -> supporting.isNotEmpty()
                        PeopleMode.Crew -> true
                    }
                }
                for (option in options) {
                    FilterChip(
                        selected = shownMode == option,
                        text = stringResource(
                            when {
                                option == PeopleMode.Cast && supporting.isNotEmpty() -> R.string.header_main_cast
                                else -> option.displayRes
                            },
                        ),
                        leadingContent = {
                            Icon(
                                painter = painterResource(option.iconRes),
                                contentDescription = null,
                                tint = TraktTheme.colors.textPrimaryOnAccent,
                                modifier = Modifier.size(19.dp),
                            )
                        },
                        onClick = {
                            onModeClick(option)
                        },
                    )
                }
            }

            val hasPeople = when (shownMode) {
                PeopleMode.Cast -> cast.isNotEmpty()
                PeopleMode.Supporting -> supporting.isNotEmpty()
                PeopleMode.Crew -> crew.isNotEmpty()
            }
            if (hasPeople) {
                InputField(
                    state = searchState,
                    border = 1.dp,
                    icon = painterResource(R.drawable.ic_search_off),
                    placeholder = stringResource(R.string.input_placeholder_search_credit_members),
                    endSlot = {
                        if (searchState.text.isNotBlank()) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = null,
                                tint = TraktTheme.colors.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .onClick {
                                        searchState.clearText()
                                    },
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (loading) {
        items(count = 6) {
            PanelMediaSkeletonCard(
                imageWidth = TraktTheme.size.verticalSmallMediaCardSize,
                modifier = Modifier
                    .padding(contentPadding)
                    .padding(bottom = 12.dp)
                    .animateItem(
                        fadeInSpec = null,
                        fadeOutSpec = null,
                    ),
            )
        }
    } else {
        @Composable
        fun EmptyView(modifier: Modifier = Modifier) {
            EmptyListCard(
                modifier = modifier
                    .height(EmptyVerticalPanelHeight)
                    .padding(contentPadding)
                    .padding(bottom = 12.dp),
            )
        }

        val query = searchState.text.toString().trim()
        when (shownMode) {
            PeopleMode.Cast, PeopleMode.Supporting -> {
                val castList = if (shownMode == PeopleMode.Supporting) supporting else cast
                val filteredCast = castList.filter { it.matchesQuery(query) }
                if (filteredCast.isNotEmpty()) {
                    items(
                        items = filteredCast,
                        key = { it.person.ids.trakt.value },
                    ) { item ->
                        CastPersonListItem(
                            person = item,
                            spoilerHidden = spoilerHidden,
                            onSpoilerReveal = onSpoilerReveal,
                            onClick = { onPersonClick(it.person, PersonCreditsRole.Acting) },
                            modifier = Modifier
                                .padding(contentPadding)
                                .padding(bottom = 12.dp)
                                .animateItem(
                                    fadeInSpec = null,
                                    fadeOutSpec = null,
                                ),
                        )
                    }
                } else {
                    item {
                        EmptyView(
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = null,
                                    fadeOutSpec = null,
                                ),
                        )
                    }
                }
            }
            PeopleMode.Crew -> {
                val filteredCrew = crew.filter { it.matchesQuery(query) }
                if (filteredCrew.isNotEmpty()) {
                    items(
                        items = filteredCrew,
                        key = { it.person.ids.trakt.value },
                    ) { item ->
                        CrewPersonListItem(
                            person = item,
                            spoilerHidden = spoilerHidden,
                            onSpoilerReveal = onSpoilerReveal,
                            onClick = { onPersonClick(it.person, null) },
                            modifier = Modifier
                                .padding(contentPadding)
                                .padding(bottom = 12.dp)
                                .animateItem(
                                    fadeInSpec = null,
                                    fadeOutSpec = null,
                                ),
                        )
                    }
                } else {
                    item {
                        EmptyView(
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = null,
                                    fadeOutSpec = null,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewPeopleSection() {
    TraktThemePreview {
        val contentPadding = PaddingValues(horizontal = TraktTheme.spacing.mainPageHorizontalSpace)
        val searchState = rememberTextFieldState()
        LazyColumn(overscrollEffect = null) {
            PeopleSection(
                contentPadding = contentPadding,
                cast = listOf(
                    CastPerson(person = PreviewData.person1, characters = listOf("Walter White")),
                ).toImmutableList(),
                crew = listOf<CrewPerson>().toImmutableList(),
                mode = PeopleMode.Cast,
                loading = false,
                spoilerHidden = false,
                searchState = searchState,
                onModeClick = {},
                onPersonClick = { _, _ -> },
            )
        }
    }
}
