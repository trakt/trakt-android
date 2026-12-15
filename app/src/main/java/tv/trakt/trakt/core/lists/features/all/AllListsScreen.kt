@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package tv.trakt.trakt.core.lists.features.all

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import tv.trakt.trakt.LocalSnackbarState
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.extensions.DevicePreview
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Ids
import tv.trakt.trakt.common.model.SlugId
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.lists.CustomList
import tv.trakt.trakt.common.model.lists.ListsItem
import tv.trakt.trakt.common.model.lists.SmartList
import tv.trakt.trakt.common.model.lists.SmartListFilters
import tv.trakt.trakt.common.model.lists.SmartListTemplate
import tv.trakt.trakt.common.model.sorting.ListsSortType
import tv.trakt.trakt.common.model.sorting.ListsSorting
import tv.trakt.trakt.common.ui.composables.rememberCacheWindow
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType.Collaborations
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType.Liked
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType.Personal
import tv.trakt.trakt.core.lists.sections.personal.model.PersonalListType.Smart
import tv.trakt.trakt.core.lists.sections.personal.ui.ListsFilters
import tv.trakt.trakt.core.lists.sections.smart.details.recipe.SmartListRecipeSheet
import tv.trakt.trakt.core.lists.sections.smart.templates.SmartListTemplatesState
import tv.trakt.trakt.core.lists.sections.smart.templates.SmartListTemplatesViewModel
import tv.trakt.trakt.core.lists.sections.smart.templates.views.SmartListTemplateCard
import tv.trakt.trakt.core.lists.sheets.CreateListSheet
import tv.trakt.trakt.core.lists.sheets.CreateListTypeSheet
import tv.trakt.trakt.core.lists.sheets.EditListSheet
import tv.trakt.trakt.core.lists.sheets.collaborators.LeaveCollaborationConfirmation
import tv.trakt.trakt.core.lists.sheets.collaborators.ManageCollaboratorsSheet
import tv.trakt.trakt.core.lists.sheets.collaborators.showListMovedSnackbar
import tv.trakt.trakt.core.share.model.LIST_SHARE_SOURCE
import tv.trakt.trakt.core.share.model.toListShareTarget
import tv.trakt.trakt.core.share.panel.LocalOpenShare
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.components.backdropimage.ScrollableBackdropImage
import tv.trakt.trakt.ui.components.confirmation.RemoveConfirmationSheet
import tv.trakt.trakt.ui.components.mediacards.list.CollaborationListDropdown
import tv.trakt.trakt.ui.components.mediacards.list.CustomListCard
import tv.trakt.trakt.ui.components.mediacards.list.PersonalListDropdown
import tv.trakt.trakt.ui.components.mediacards.list.SmartListCard
import tv.trakt.trakt.ui.components.mediacards.skeletons.CustomListSkeletonCard
import tv.trakt.trakt.ui.components.sorting.sheets.SortSelectionSheet
import tv.trakt.trakt.ui.theme.HorizontalImageAspectRatio
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun AllListsScreen(
    viewModel: AllListsViewModel,
    templatesViewModel: SmartListTemplatesViewModel,
    scrollToTemplates: Boolean,
    modifier: Modifier = Modifier,
    onNavigateList: (CustomList) -> Unit,
    onNavigatePersonalList: (CustomList) -> Unit,
    onNavigateSmartList: (SmartList) -> Unit,
    onNavigateCreateSmartList: () -> Unit,
    onNavigateEditSmartList: (SmartList) -> Unit,
    onNavigateSmartListTemplate: (SmartListFilters, String) -> Unit,
    onNavigateListReorder: (CustomList) -> Unit,
    onNavigateAddFromLists: (CustomList) -> Unit,
    onNavigateListsReorder: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateUser: (User) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val templatesState by templatesViewModel.state.collectAsStateWithLifecycle()

    var createListTypeSheet by remember { mutableStateOf(false) }
    var createListSheet by remember { mutableStateOf(false) }
    var editListSheet by remember { mutableStateOf<CustomList?>(null) }
    var collaboratorsSheet by remember { mutableStateOf<CustomList?>(null) }
    var leaveCollaborationList by remember { mutableStateOf<CustomList?>(null) }
    var smartListToDelete by remember { mutableStateOf<SmartList?>(null) }
    var smartListRecipe by remember { mutableStateOf<SmartList?>(null) }
    var sortSheet by remember { mutableStateOf<ListsSorting?>(null) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val openShare = LocalOpenShare.current
    val resources = LocalResources.current
    val snackbar = LocalSnackbarState.current

    LaunchedEffect(state.info) {
        state.info?.let { info ->
            scope.launch {
                snackbar.showSnackbar(message = info.get(context))
            }
            viewModel.clearInfo()
        }
    }

    AllListsScreen(
        state = state,
        templatesState = templatesState,
        scrollToTemplates = scrollToTemplates,
        modifier = modifier,
        onListClick = onNavigateList,
        onListPersonalClick = onNavigatePersonalList,
        onSmartListClick = onNavigateSmartList,
        onCreateClick = { createListTypeSheet = true },
        onReorderClick = onNavigateListsReorder,
        onListEditClick = { editListSheet = it },
        onCollaboratorsClick = { collaboratorsSheet = it },
        onLeaveCollaborationClick = { leaveCollaborationList = it },
        onListReorderClick = onNavigateListReorder,
        onAddFromListsClick = onNavigateAddFromLists,
        onListShareClick = { list ->
            state.user?.let { user ->
                openShare(user.toListShareTarget(list.ids.slug, list.name, source = LIST_SHARE_SOURCE))
            }
        },
        onSmartListDeleteClick = { smartListToDelete = it },
        onSmartListEditClick = onNavigateEditSmartList,
        onSmartListRecipeClick = { smartListRecipe = it },
        onSmartListTemplateClick = { template, name -> onNavigateSmartListTemplate(template.filters, name) },
        onSmartListTemplatesCollapse = templatesViewModel::setCollapsed,
        onFilterClick = viewModel::setFilter,
        onSortClick = {
            if (!state.loading.isLoading && !state.loadingMore.isLoading) {
                sortSheet = state.sorting
            }
        },
        onEndOfList = viewModel::loadMoreData,
        onBackClick = onNavigateBack,
        onUserClick = onNavigateUser,
    )

    CreateListTypeSheet(
        active = createListTypeSheet,
        onCreateList = { createListSheet = true },
        onCreateSmartList = onNavigateCreateSmartList,
        onDismiss = { createListTypeSheet = false },
    )

    CreateListSheet(
        active = createListSheet,
        onListCreated = {
            viewModel.loadData(reload = true)
        },
        onAddCollaboratorsClick = { collaboratorsSheet = it },
        onDismiss = { createListSheet = false },
    )

    EditListSheet(
        active = editListSheet != null,
        list = editListSheet,
        onDismiss = { editListSheet = null },
    )

    ManageCollaboratorsSheet(
        active = collaboratorsSheet != null,
        list = collaboratorsSheet,
        onListMoved = { list, destination ->
            scope.launch {
                val viewed = snackbar.showListMovedSnackbar(resources, list.name, destination)
                if (viewed) {
                    viewModel.logMovedListView()
                    viewModel.setFilter(destination)
                }
            }
        },
        onDismiss = { collaboratorsSheet = null },
    )

    LeaveCollaborationConfirmation(
        list = leaveCollaborationList,
        onDismiss = { leaveCollaborationList = null },
    )

    SmartListRecipeSheet(
        list = smartListRecipe,
        onDismiss = { smartListRecipe = null },
    )

    RemoveConfirmationSheet(
        active = smartListToDelete != null,
        title = stringResource(R.string.confirmation_title_delete_list),
        message = stringResource(
            R.string.warning_prompt_delete_list,
            smartListToDelete?.name.orEmpty(),
        ),
        onYes = {
            smartListToDelete?.let { viewModel.deleteSmartList(it.ids.trakt) }
            smartListToDelete = null
        },
        onNo = { smartListToDelete = null },
    )

    SortSelectionSheet(
        active = sortSheet != null,
        selectedType = sortSheet?.type,
        selectedOrder = sortSheet?.order,
        typeOptions = remember { ListsSortType.entries.toImmutableList() },
        onResult = { type, order ->
            viewModel.setSorting(ListsSorting(type = type, order = order))
        },
        onDismiss = { sortSheet = null },
    )
}

@Composable
private fun AllListsScreen(
    state: AllListsState,
    modifier: Modifier = Modifier,
    templatesState: SmartListTemplatesState = SmartListTemplatesState(),
    scrollToTemplates: Boolean = false,
    onListClick: (CustomList) -> Unit = {},
    onListPersonalClick: (CustomList) -> Unit = {},
    onSmartListClick: (SmartList) -> Unit = {},
    onCreateClick: () -> Unit = {},
    onReorderClick: () -> Unit = {},
    onListEditClick: (CustomList) -> Unit = {},
    onCollaboratorsClick: (CustomList) -> Unit = {},
    onLeaveCollaborationClick: (CustomList) -> Unit = {},
    onListReorderClick: (CustomList) -> Unit = {},
    onAddFromListsClick: (CustomList) -> Unit = {},
    onListShareClick: (CustomList) -> Unit = {},
    onSmartListDeleteClick: (SmartList) -> Unit = {},
    onSmartListEditClick: (SmartList) -> Unit = {},
    onSmartListRecipeClick: (SmartList) -> Unit = {},
    onSmartListTemplateClick: (SmartListTemplate, String) -> Unit = { _, _ -> },
    onSmartListTemplatesCollapse: (Boolean) -> Unit = {},
    onFilterClick: (PersonalListType) -> Unit = {},
    onSortClick: () -> Unit = {},
    onEndOfList: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onUserClick: (User) -> Unit = {},
) {
    val listState = rememberLazyListState()

    val isScrolledToBottom by remember(state.items) {
        derivedStateOf {
            !state.items.isNullOrEmpty() &&
                listState.firstVisibleItemIndex >= (state.items.size - 3)
        }
    }

    LaunchedEffect(isScrolledToBottom) {
        if (isScrolledToBottom) {
            onEndOfList()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary),
    ) {
        val contentVerticalPadding = PaddingValues(
            top = WindowInsets.statusBars.asPaddingValues()
                .calculateTopPadding(),
            bottom = WindowInsets.navigationBars.asPaddingValues()
                .calculateBottomPadding()
                .plus(TraktTheme.size.navigationBarHeight * 2),
        )

        val contentHorizontalPadding = PaddingValues(
            horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
        )

        ScrollableBackdropImage(
            scrollState = listState,
        )

        val listVisible = remember(state.items?.size, state.loading) {
            !state.items.isNullOrEmpty() && state.loading == Done
        }

        val templatesActive = state.filter == Smart && state.user != null && state.loading == Done
        val templates = templatesState.templates
            ?.takeIf { templatesActive }
            .orEmpty()
        val templatesLoading = templatesActive && templatesState.templates == null
        val emptyVisible = state.items?.isEmpty() == true &&
            state.loading == Done &&
            templates.isEmpty() &&
            !templatesLoading
        var templatesScrolled by rememberSaveable { mutableStateOf(!scrollToTemplates) }

        LaunchedEffect(templates.isNotEmpty()) {
            if (templatesScrolled || templates.isEmpty()) return@LaunchedEffect
            templatesScrolled = true
            if (templatesState.collapsed) onSmartListTemplatesCollapse(false)
            val headerIndex = 2 + (state.items?.size ?: 0) + (if (emptyVisible) 1 else 0)
            listState.animateScrollToItem(headerIndex)
        }

        LazyColumn(
            state = listState,
            cacheWindow = rememberCacheWindow(0.5F),
            verticalArrangement = spacedBy(0.dp),
            contentPadding = contentVerticalPadding,
            overscrollEffect = null,
            userScrollEnabled = !state.loading.isLoading,
            modifier = modifier,
        ) {
            item {
                TitleBar(
                    actionsVisible = state.filter == Personal &&
                        state.user != null &&
                        state.loading == Done &&
                        (state.items?.size ?: 0) > 1,
                    onCreateClick = onCreateClick,
                    onSortClick = onSortClick,
                    onReorderClick = onReorderClick,
                    modifier = Modifier
                        .padding(contentHorizontalPadding)
                        .onClick(onClick = onBackClick)
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        ),
                )
            }

            item {
                ListsFilters(
                    height = 32.dp,
                    paddingHorizontal = contentHorizontalPadding,
                    paddingVertical = PaddingValues(bottom = 20.dp),
                    selected = state.filter,
                    onClick = onFilterClick,
                    modifier = Modifier.animateItem(
                        fadeInSpec = null,
                        fadeOutSpec = null,
                    ),
                )
            }

            itemsIndexed(
                items = state.items ?: EmptyImmutableList,
                key = { _, item -> item.id.value },
            ) { index, item ->
                val verticalPadding = when (index) {
                    0 -> 0.dp
                    else -> 18.dp
                }
                val cardModifier = Modifier
                    .padding(contentHorizontalPadding)
                    .padding(top = verticalPadding)
                    .aspectRatio(HorizontalImageAspectRatio)
                    .animateItem(
                        fadeInSpec = null,
                        fadeOutSpec = null,
                    )

                when (item) {
                    is ListsItem.Smart -> {
                        if (listVisible) {
                            SmartListCard(
                                smartList = item.list,
                                onClick = { onSmartListClick(item.list) },
                                onDeleteClick = { onSmartListDeleteClick(item.list) },
                                onEditClick = { onSmartListEditClick(item.list) },
                                onRecipeClick = { onSmartListRecipeClick(item.list) },
                                modifier = cardModifier,
                            )
                        }
                    }
                    is ListsItem.Custom -> {
                        val list = item.list
                        when (state.filter) {
                            Personal if listVisible -> {
                                CustomListCard(
                                    list = list,
                                    privacyVisible = true,
                                    onClick = { onListPersonalClick(list) },
                                    onUserClick = onUserClick,
                                    modifier = cardModifier,
                                    moreContent = {
                                        PersonalListDropdown(
                                            reorderEnabled = (list.itemCount ?: 0) > 0,
                                            onEditClick = { onListEditClick(list) },
                                            onReorderClick = { onListReorderClick(list) },
                                            onAddFromListsClick = { onAddFromListsClick(list) },
                                            onCollaboratorsClick = { onCollaboratorsClick(list) },
                                            onShareClick = { onListShareClick(list) },
                                        )
                                    },
                                )
                            }
                            Liked if listVisible -> {
                                CustomListCard(
                                    list = list,
                                    liked = true,
                                    likesVisible = true,
                                    onClick = { onListClick(list) },
                                    onUserClick = onUserClick,
                                    modifier = cardModifier,
                                )
                            }
                            Collaborations if listVisible -> {
                                val yours = list.user.ids.trakt == state.user?.ids?.trakt
                                CustomListCard(
                                    list = list,
                                    yours = yours,
                                    onClick = {
                                        when {
                                            yours -> onListPersonalClick(list)
                                            else -> onListClick(list)
                                        }
                                    },
                                    onUserClick = onUserClick,
                                    modifier = cardModifier,
                                    moreContent = {
                                        when {
                                            yours -> {
                                                PersonalListDropdown(
                                                    reorderEnabled = (list.itemCount ?: 0) > 0,
                                                    onEditClick = { onListEditClick(list) },
                                                    onReorderClick = { onListReorderClick(list) },
                                                    onAddFromListsClick = { onAddFromListsClick(list) },
                                                    onCollaboratorsClick = { onCollaboratorsClick(list) },
                                                    onShareClick = { onListShareClick(list) },
                                                )
                                            }
                                            else -> {
                                                CollaborationListDropdown(
                                                    onAddFromListsClick = { onAddFromListsClick(list) },
                                                    onLeaveClick = { onLeaveCollaborationClick(list) },
                                                )
                                            }
                                        }
                                    },
                                )
                            }
                            else -> {
                                // Noop
                            }
                        }
                    }
                }
            }

            items(
                count = when {
                    state.loading.isLoading -> 6
                    state.loadingMore.isLoading -> 1
                    else -> 0
                },
            ) { index ->
                CustomListSkeletonCard(
                    modifier = Modifier
                        .padding(contentHorizontalPadding)
                        .padding(
                            top = when (index) {
                                0 if state.items.isNullOrEmpty() -> 0.dp
                                else -> 18.dp
                            },
                        )
                        .aspectRatio(HorizontalImageAspectRatio)
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        ),
                )
            }

            if (emptyVisible) {
                item {
                    ContentEmptyView(
                        modifier = Modifier
                            .padding(contentHorizontalPadding)
                            .animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                            ),
                    )
                }
            }

            if (templates.isNotEmpty()) {
                item(key = "smart_templates_header") {
                    TraktSectionHeader(
                        title = stringResource(R.string.list_title_smart_list_templates),
                        subtitle = stringResource(R.string.smart_list_templates_intro),
                        chevron = false,
                        collapsed = templatesState.collapsed,
                        onCollapseClick = { onSmartListTemplatesCollapse(!templatesState.collapsed) },
                        modifier = Modifier
                            .padding(contentHorizontalPadding)
                            .padding(
                                top = if (state.items.isNullOrEmpty()) 0.dp else 32.dp,
                                bottom = 16.dp,
                            ),
                    )
                }

                items(
                    items = if (templatesState.collapsed) EmptyImmutableList else templates,
                    key = { "smart_template_${it.id}" },
                ) { template ->
                    SmartListTemplateCard(
                        template = template,
                        onClick = { name -> onSmartListTemplateClick(template, name) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(contentHorizontalPadding)
                            .padding(bottom = 18.dp)
                            .animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TitleBar(
    actionsVisible: Boolean,
    onCreateClick: () -> Unit,
    onSortClick: () -> Unit,
    onReorderClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .height(TraktTheme.size.titleBarHeight)
            .graphicsLayer {
                translationX = -2.dp.toPx()
            },
    ) {
        Row(
            verticalAlignment = CenterVertically,
            horizontalArrangement = spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back_arrow),
                tint = TraktTheme.colors.textPrimary,
                contentDescription = null,
            )
            TraktHeader(
                title = stringResource(R.string.list_title_personal_lists),
            )
        }

        Row(
            verticalAlignment = CenterVertically,
            horizontalArrangement = spacedBy(20.dp),
        ) {
            if (actionsVisible) {
                Icon(
                    painter = painterResource(R.drawable.ic_sort),
                    contentDescription = null,
                    tint = TraktTheme.colors.textPrimary,
                    modifier = Modifier
                        .size(22.dp)
                        .onClick(onClick = onSortClick),
                )

                Icon(
                    painter = painterResource(R.drawable.ic_reorder),
                    contentDescription = null,
                    tint = TraktTheme.colors.textPrimary,
                    modifier = Modifier
                        .size(22.dp)
                        .onClick(onClick = onReorderClick),
                )
            }

            Icon(
                painter = painterResource(R.drawable.ic_plus),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier
                    .graphicsLayer {
                        translationX = 1.dp.toPx()
                    }
                    .size(22.dp)
                    .onClick(onClick = onCreateClick),
            )
        }
    }
}

@Composable
private fun ContentEmptyView(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.list_placeholder_empty),
        color = TraktTheme.colors.textSecondary,
        style = TraktTheme.typography.heading6,
        modifier = modifier,
    )
}

@DevicePreview
@Composable
internal fun AllListsScreenPreview() {
    TraktTheme {
        AllListsScreen(
            state = AllListsState(),
        )
    }
}

@DevicePreview
@Composable
private fun AllListsScreenPersonalPreview() {
    TraktTheme {
        AllListsScreen(
            state = AllListsState(
                user = PreviewData.user1,
                filter = Personal,
                loading = Done,
                items = persistentListOf(
                    ListsItem.Custom(PreviewData.customList1),
                    ListsItem.Custom(
                        PreviewData.customList1.copy(
                            ids = Ids(trakt = TraktId(2), slug = SlugId("second")),
                        ),
                    ),
                ),
            ),
        )
    }
}
