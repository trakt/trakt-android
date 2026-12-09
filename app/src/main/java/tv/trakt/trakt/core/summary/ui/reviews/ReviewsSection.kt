@file:OptIn(ExperimentalFoundationApi::class)
@file:Suppress("FunctionName")

package tv.trakt.trakt.core.summary.ui.reviews

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.helpers.extensions.EmptyImmutableList
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.reactions.Reaction
import tv.trakt.trakt.common.model.reactions.ReactionsSummary
import tv.trakt.trakt.core.comments.features.translation.model.CommentTranslations
import tv.trakt.trakt.core.comments.model.CommentsFilter
import tv.trakt.trakt.core.comments.model.commentsLanguageDisplayName
import tv.trakt.trakt.core.comments.ui.CommentCard
import tv.trakt.trakt.core.comments.ui.CommentSkeletonCard
import tv.trakt.trakt.core.comments.ui.CommentsLanguageDropdown
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.EmptyListCard
import tv.trakt.trakt.ui.components.EmptyVerticalPanelHeight
import tv.trakt.trakt.ui.components.TraktSectionHeader
import tv.trakt.trakt.ui.components.chips.FilterChip
import tv.trakt.trakt.ui.components.chips.FilterChipGroup
import tv.trakt.trakt.ui.theme.TraktTheme

@Immutable
internal data class ReviewsState(
    val user: User? = null,
    val comments: ImmutableList<Comment> = EmptyImmutableList,
    val replies: ImmutableMap<Int, ImmutableList<Comment>> = persistentMapOf(),
    val repliesLoading: ImmutableSet<Int> = persistentSetOf(),
    val loading: Boolean = false,
    val filter: CommentsFilter = CommentsFilter.Popular,
    val language: String? = null,
    val reactions: ImmutableMap<Int, ReactionsSummary> = persistentMapOf(),
    val userReactions: ImmutableMap<Int, Reaction?> = persistentMapOf(),
    val translations: CommentTranslations = CommentTranslations(),
    val progressTotal: Int? = null,
    val mediaWatched: Boolean = false,
)

internal fun LazyListScope.ReviewsSection(
    contentPadding: PaddingValues,
    state: ReviewsState,
    onFilterClick: ((CommentsFilter) -> Unit),
    onLanguageClick: ((String?) -> Unit),
    onRepliesClick: ((Comment) -> Unit),
    onRequestReactions: ((Comment) -> Unit),
    onReactionClick: ((Reaction, Comment) -> Unit),
    onNewCommentClick: (() -> Unit)? = null,
    onReplyClick: ((Comment) -> Unit)? = null,
    onReplyUserClick: ((Comment, User) -> Unit)? = null,
    onEditCommentClick: ((Comment) -> Unit)? = null,
    onDeleteCommentClick: ((Comment) -> Unit)? = null,
    onDeleteReplyClick: ((Comment) -> Unit)? = null,
    onTranslateClick: ((Comment) -> Unit)? = null,
    onRevealSpoiler: (() -> Unit)? = null,
    onUserClick: ((User) -> Unit)? = null,
) {
    item(
        key = "reviews_header",
    ) {
        Column(
            verticalArrangement = spacedBy(12.dp),
            modifier = Modifier
                .padding(contentPadding)
                .padding(bottom = 11.dp)
                .graphicsLayer {
                    translationY = -2.dp.toPx()
                },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = spacedBy(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TraktSectionHeader(
                    title = stringResource(R.string.list_title_comments),
                    chevron = false,
                    collapsable = false,
                    modifier = Modifier.weight(1F),
                )

                if (state.user != null) {
                    Icon(
                        painter = painterResource(R.drawable.ic_comment_plus),
                        contentDescription = null,
                        tint = TraktTheme.colors.textPrimary,
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer {
                                translationY = 2.5.dp.toPx()
                            }
                            .onClick {
                                onNewCommentClick?.invoke()
                            },
                    )
                }

                CommentsLanguageDropdown(
                    language = state.language,
                    enabled = !state.loading,
                    iconSize = 20.dp,
                    onLanguageClick = onLanguageClick,
                    modifier = Modifier.graphicsLayer {
                        translationY = 2.dp.toPx()
                    },
                )
            }
            FilterChipGroup(
                paddingVertical = PaddingValues(bottom = 3.dp),
            ) {
                for (filter in CommentsFilter.entries) {
                    FilterChip(
                        selected = state.filter == filter,
                        text = stringResource(filter.displayRes),
                        leadingContent = {
                            Icon(
                                painter = painterResource(filter.iconRes),
                                contentDescription = null,
                                tint = TraktTheme.colors.textPrimaryOnAccent,
                                modifier = Modifier.size(19.dp),
                            )
                        },
                        onClick = {
                            onFilterClick(filter)
                        },
                    )
                }
            }
        }
    }

    if (state.loading) {
        items(count = 3) {
            CommentSkeletonCard(
                corner = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TraktTheme.size.commentCardSize)
                    .padding(contentPadding)
                    .padding(bottom = 16.dp)
                    .animateItem(
                        fadeInSpec = null,
                        fadeOutSpec = null,
                    ),
            )
        }
    } else {
        val comments = state.comments
        if (comments.isNotEmpty()) {
            items(
                items = comments,
                key = { it.id },
            ) { comment ->
                val isUserComment = comment.user.ids.trakt == state.user?.ids?.trakt

                CommentCard(
                    user = state.user,
                    comment = comment,
                    replies = state.replies[comment.id] ?: EmptyImmutableList,
                    repliesLoading = state.repliesLoading.contains(comment.id),
                    reactions = state.reactions,
                    userReactions = state.userReactions,
                    translations = state.translations,
                    replyEnabled = state.user != null && !isUserComment,
                    repliesButtonEnabled = true,
                    repliesCountEnabled = false,
                    progressTotal = state.progressTotal,
                    mediaWatched = state.mediaWatched,
                    onRequestReactions = { onRequestReactions(it) },
                    onReactionClick = { reaction, target -> onReactionClick(reaction, target) },
                    onRepliesClick = { onRepliesClick(comment) },
                    onReplyClick = { onReplyClick?.invoke(it) },
                    onReplyUserClick = { target, user -> onReplyUserClick?.invoke(target, user) },
                    onEditClick = { onEditCommentClick?.invoke(comment) },
                    onDeleteClick = { onDeleteCommentClick?.invoke(comment) },
                    onDeleteReplyClick = { onDeleteReplyClick?.invoke(it) },
                    onTranslateClick = onTranslateClick,
                    onRevealSpoiler = onRevealSpoiler,
                    onUserClick = onUserClick,
                    modifier = Modifier
                        .padding(contentPadding)
                        .padding(bottom = 16.dp)
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        ),
                )
            }
        } else {
            item {
                val languageName = remember(state.language) {
                    commentsLanguageDisplayName(state.language)
                }

                EmptyListCard(
                    text = when (languageName) {
                        null -> {
                            stringResource(R.string.list_placeholder_comments)
                        }
                        else -> {
                            stringResource(
                                R.string.list_placeholder_comments_language,
                                languageName,
                            )
                        }
                    },
                    modifier = Modifier
                        .height(EmptyVerticalPanelHeight)
                        .padding(contentPadding)
                        .padding(bottom = 12.dp)
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                        ),
                )
            }
        }
    }
}

@OptIn(ExperimentalCoilApi::class)
@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun PreviewReviewsSection() {
    TraktTheme {
        val previewHandler = AsyncImagePreviewHandler {
            ColorImage(Color.LightGray.toArgb())
        }
        val contentPadding = PaddingValues(
            horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
        )
        val comments = listOf(
            PreviewData.comment1.copy(comment = "One of the best seasons yet."),
            PreviewData.comment1.copy(id = 2, userRating = 8, comment = "Slow start, strong finish."),
        ).toImmutableList()

        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
            LazyColumn(
                overscrollEffect = null,
                modifier = Modifier
                    .fillMaxSize()
                    .background(TraktTheme.colors.backgroundPrimary),
            ) {
                ReviewsSection(
                    contentPadding = contentPadding,
                    state = ReviewsState(
                        user = PreviewData.user1,
                        comments = comments,
                    ),
                    onFilterClick = {},
                    onLanguageClick = {},
                    onRepliesClick = {},
                    onRequestReactions = {},
                    onReactionClick = { _, _ -> },
                )
            }
        }
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun PreviewReviewsSectionEmptyLanguage() {
    TraktTheme {
        val contentPadding = PaddingValues(
            horizontal = TraktTheme.spacing.mainPageHorizontalSpace,
        )

        LazyColumn(
            overscrollEffect = null,
            modifier = Modifier
                .fillMaxSize()
                .background(TraktTheme.colors.backgroundPrimary),
        ) {
            ReviewsSection(
                contentPadding = contentPadding,
                state = ReviewsState(
                    user = PreviewData.user1,
                    language = "de",
                ),
                onFilterClick = {},
                onLanguageClick = {},
                onRepliesClick = {},
                onRequestReactions = {},
                onReactionClick = { _, _ -> },
            )
        }
    }
}
