package tv.trakt.trakt.core.main.ui.menubar

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import tv.trakt.trakt.common.core.search.model.SearchFilter
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.discover.navigation.DiscoverDestination
import tv.trakt.trakt.core.home.navigation.HomeDestination
import tv.trakt.trakt.core.lists.navigation.ListsDestination
import tv.trakt.trakt.core.main.MainSearchState
import tv.trakt.trakt.core.main.MainSearchStateHolder
import tv.trakt.trakt.core.main.model.NavigationItem
import tv.trakt.trakt.core.profile.navigation.ProfileDestination
import tv.trakt.trakt.core.search.navigation.SearchDestination
import tv.trakt.trakt.core.search.views.SearchFiltersList
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.InputField
import tv.trakt.trakt.ui.components.usertier.UserAvatar
import tv.trakt.trakt.ui.theme.TraktTheme

private val menuBarPillHeight = 64.dp
private val pillPadding = 6.dp
private val itemsSpacing = 8.dp
private val searchCardShape = RoundedCornerShape(24.dp)

private val navigationItems = listOf(
    NavigationItem(
        destination = HomeDestination,
        label = R.string.page_title_home,
        iconOn = R.drawable.ic_home_on,
        iconOff = R.drawable.ic_home_off,
    ),
    NavigationItem(
        destination = DiscoverDestination,
        label = R.string.page_title_shows,
        iconOn = R.drawable.ic_discover_on,
        iconOff = R.drawable.ic_discover_off,
    ),
    NavigationItem(
        destination = ListsDestination,
        label = R.string.page_title_lists,
        iconOn = R.drawable.ic_lists_on,
        iconOff = R.drawable.ic_lists_off,
    ),
)

private val searchItem = NavigationItem(
    destination = SearchDestination,
    label = R.string.page_title_search,
    iconOn = R.drawable.ic_search_on,
    iconOff = R.drawable.ic_search_off,
)

@Composable
internal fun TraktMenuBar(
    currentDestination: NavDestination?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    user: User? = null,
    searchState: MainSearchStateHolder,
    onSelected: (NavigationItem) -> Unit = {},
    onProfileSelected: () -> Unit = {},
    onReselected: () -> Unit = {},
) {
    TraktMenuBarContent(
        destination = currentDestination,
        modifier = modifier,
        enabled = enabled,
        user = user,
        stateHolder = searchState,
        onSelected = onSelected,
        onProfileClick = onProfileSelected,
        onReselected = onReselected,
    )
}

@Composable
private fun TraktMenuBarContent(
    destination: NavDestination?,
    modifier: Modifier = Modifier,
    stateHolder: MainSearchStateHolder,
    enabled: Boolean = true,
    user: User? = null,
    onSelected: (NavigationItem) -> Unit = {},
    onProfileClick: () -> Unit = {},
    onReselected: () -> Unit = {},
) {
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(stateHolder.searchState.requestFocus) {
        if (stateHolder.searchState.requestFocus) {
            val _ = runCatching {
                searchFocusRequester.requestFocus()
            }
        }
    }

    val onItemClick: (NavigationItem) -> Unit = { item ->
        if (enabled) {
            if (destination?.hasRoute(item.destination::class) == true) {
                onReselected()
                if (stateHolder.searchVisible) {
                    val _ = runCatching {
                        searchFocusRequester.requestFocus()
                    }
                }
            } else {
                onSelected(item)
            }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = spacedBy(itemsSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val items = remember(user) {
            when (user) {
                null -> navigationItems.take(1)
                else -> navigationItems
            }
        }

        SearchContent(
            enabled = enabled,
            queryState = stateHolder.queryState,
            filter = stateHolder.searchInput.filter,
            visible = stateHolder.searchVisible,
            searchFocusRequester = searchFocusRequester,
            onFilterClick = stateHolder.onSearchFilter,
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                horizontalArrangement = spacedBy(itemsSpacing),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(menuBarPillHeight),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .floatingContainer(CircleShape)
                        .padding(horizontal = pillPadding),
                ) {
                    items.forEach { item ->
                        NavigationTab(
                            icon = item.iconOn,
                            iconOff = item.iconOff,
                            selected = destination.isInHierarchy(item),
                            onClick = { onItemClick(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    val profileSelected = destination
                        ?.hierarchy
                        ?.any { it.hasRoute(ProfileDestination::class) } == true

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f),
                    ) {
                        ProfileItem(
                            user = user,
                            selected = profileSelected,
                            onClick = {
                                if (enabled && !profileSelected) {
                                    onProfileClick()
                                }
                            },
                        )
                    }
                }

                if (user != null) {
                    NavigationTab(
                        icon = searchItem.iconOn,
                        iconOff = searchItem.iconOff,
                        selected = destination.isInHierarchy(searchItem),
                        onClick = { onItemClick(searchItem) },
                        modifier = Modifier
                            .size(menuBarPillHeight)
                            .floatingContainer(CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavigationTab(
    @DrawableRes icon: Int,
    @DrawableRes iconOff: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .onClick(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(if (selected) icon else iconOff),
            contentDescription = null,
            tint = when {
                selected -> TraktTheme.colors.accent
                else -> TraktTheme.colors.navigationContent
            },
        )
    }
}

@Composable
fun ProfileItem(
    modifier: Modifier = Modifier,
    user: User? = null,
    selected: Boolean = false,
    onClick: () -> Unit = {},
) {
    val size = 26.dp
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .onClick(onClick = onClick),
    ) {
        val vipAccent = TraktTheme.colors.vipAccent
        val accent = TraktTheme.colors.accent

        val borderColor = remember(user?.isAnyVip, selected) {
            when {
                selected -> accent
                user?.isAnyVip == true -> vipAccent
                else -> White
            }
        }

        if (user != null) {
            UserAvatar(
                user = user,
                borderWidth = 2.dp,
                borderColor = borderColor,
                ringColor = if (selected) accent else null,
                modifier = Modifier.size(size),
            )
        } else {
            Image(
                painter = painterResource(R.drawable.ic_person_placeholder),
                contentDescription = null,
                modifier = Modifier
                    .size(size)
                    .border(2.dp, borderColor, CircleShape)
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun SearchContent(
    visible: Boolean,
    enabled: Boolean,
    searchFocusRequester: FocusRequester,
    queryState: TextFieldState,
    filter: SearchFilter,
    onFilterClick: (SearchFilter) -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = 200, delayMillis = 200)) + expandVertically(),
        exit = fadeOut(tween(durationMillis = 200)) + shrinkVertically(),
    ) {
        Column(
            verticalArrangement = spacedBy(16.dp, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxWidth()
                .floatingContainer(searchCardShape)
                .padding(16.dp),
        ) {
            SearchFiltersList(
                selectedFilter = filter,
                onFilterClick = {
                    if (!visible) {
                        return@SearchFiltersList
                    }
                    onFilterClick(it)
                },
                modifier = Modifier
                    .fillMaxWidth(),
            )

            InputField(
                state = queryState,
                placeholder = stringResource(filter.placeholderRes),
                icon = painterResource(R.drawable.ic_search_off),
                enabled = enabled && visible,
                endSlot = {
                    if (queryState.text.isNotBlank()) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = null,
                            tint = TraktTheme.colors.textSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .onClick {
                                    queryState.clearText()
                                },
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(searchFocusRequester),
            )
        }
    }
}

@Composable
private fun Modifier.floatingContainer(shape: Shape): Modifier {
    val shadow = when {
        TraktTheme.colors.isLight -> Shadow(
            radius = 8.dp,
            color = Color.Black,
            spread = 0.dp,
            alpha = 0.12F,
        )
        else -> Shadow(
            radius = 8.dp,
            color = Color.Black,
            spread = 0.dp,
            alpha = 0.32F,
        )
    }
    return this
        .dropShadow(shape = shape, shadow = shadow)
        .background(TraktTheme.colors.navigationContainer, shape)
        .clip(shape)
}

private fun NavDestination?.isInHierarchy(item: NavigationItem): Boolean {
    return this
        ?.hierarchy
        ?.any { it.hasRoute(item.destination::class) } == true
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        TraktMenuBarContent(
            destination = null,
            user = PreviewData.user1,
            stateHolder = MainSearchStateHolder(),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewGuest() {
    TraktThemePreview {
        TraktMenuBarContent(
            destination = null,
            user = null,
            stateHolder = MainSearchStateHolder(),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewSearch() {
    TraktThemePreview {
        TraktMenuBarContent(
            destination = null,
            stateHolder = MainSearchStateHolder(
                searchState = MainSearchState(
                    searchVisible = true,
                ),
            ),
            user = PreviewData.user1,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(widthDp = 360, backgroundColor = 0xFF000000, showBackground = true)
@Composable
private fun PreviewNarrow() {
    TraktThemePreview {
        TraktMenuBarContent(
            destination = null,
            user = PreviewData.user1,
            stateHolder = MainSearchStateHolder(),
            modifier = Modifier.padding(16.dp),
        )
    }
}
