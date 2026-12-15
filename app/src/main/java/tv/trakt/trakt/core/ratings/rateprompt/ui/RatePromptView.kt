@file:OptIn(ExperimentalCoilApi::class)

package tv.trakt.trakt.core.ratings.rateprompt.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight.Companion.W500
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.collections.immutable.toImmutableList
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.onEmptyClick
import tv.trakt.trakt.common.model.Images.Size
import tv.trakt.trakt.common.model.reactions.MediaReaction
import tv.trakt.trakt.common.model.reactions.MediaReactionsSummary
import tv.trakt.trakt.core.ratings.rateprompt.model.RatePromptMedia
import tv.trakt.trakt.core.ratings.rateprompt.model.RatePromptMedia.MovieMedia
import tv.trakt.trakt.core.ratings.rateprompt.model.RatePromptMedia.ShowMedia
import tv.trakt.trakt.core.ratings.ui.RatingSeparator
import tv.trakt.trakt.core.ratings.ui.ratingbar.UserRatingBar
import tv.trakt.trakt.core.reactions.media.MediaReactionsView
import tv.trakt.trakt.core.reactions.media.MediaReactionsViewModel
import tv.trakt.trakt.core.reactions.media.ui.MediaReactionsBadge
import tv.trakt.trakt.core.share.model.toShareTarget
import tv.trakt.trakt.core.share.panel.LocalOpenShare
import tv.trakt.trakt.core.share.panel.ShareIconButton
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.AutoDismissButton
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.VerticalImageAspectRatio
import java.time.Instant

private val ratePrompts = listOf(
    R.string.text_rate_prompt_1,
    R.string.text_rate_prompt_2,
    R.string.text_rate_prompt_3,
)

private val viewShape = RoundedCornerShape(20.dp)
private val viewPadding = 7.dp
private val imageShape = RoundedCornerShape(14.dp)
private val imageHeight = 76.dp
private val imageShadow = 3.dp
private val ratingItemsSpace = 8.dp

@Composable
internal fun RatePromptView(
    modifier: Modifier = Modifier,
    viewModel: RatePromptViewModel = koinViewModel(),
    reactionsViewModel: MediaReactionsViewModel,
    media: RatePromptMedia,
    onMediaClick: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openShare = LocalOpenShare.current
    var reactionsActive by remember { mutableStateOf(false) }

    LaunchedEffect(media.id) {
        viewModel.onPromptShown()
    }

    Box(
        modifier = modifier
            .dropShadow(
                shape = viewShape,
                shadow = remember {
                    Shadow(
                        radius = 1.dp,
                        color = Color.Black,
                        spread = 0.75.dp,
                        alpha = 0.1F,
                    )
                },
            )
            .background(
                color = TraktTheme.colors.navigationContainer,
                shape = viewShape,
            )
            .onEmptyClick()
            .animateContentSize(
                animationSpec = spring(
                    stiffness = 1200F,
                    visibilityThreshold = IntSize.VisibilityThreshold,
                ),
            ),
    ) {
        ExpandedView(
            key = media.id.toString(),
            image = media.images?.getPosterUrl(Size.Thumb),
            title = media.title,
            subtitle = when (state.dismissing) {
                null -> stringResource(remember(media.id) { ratePrompts.random() })
                else -> stringResource(R.string.text_share_prompt)
            },
            rating = state.rating,
            favorite = state.favorite,
            favoriteVisible = media is MovieMedia,
            favoriteLoading = state.loading.isLoading,
            dismissing = state.dismissing,
            dismissPaused = reactionsActive,
            onMediaClick = onMediaClick,
            onShareClick = {
                viewModel.onInteraction()
                openShare(
                    when (media) {
                        is MovieMedia -> media.movie.toShareTarget(WATCHED_PROMPT_SOURCE)
                        is ShowMedia -> media.show.toShareTarget(WATCHED_PROMPT_SOURCE)
                    },
                )
            },
            onCloseClick = {
                viewModel.dismiss()
            },
            onRate = { newRating ->
                when (newRating == null) {
                    true -> viewModel.removeRating()
                    false -> viewModel.addRating(newRating)
                }
            },
            onFavoriteClick = {
                when (state.favorite) {
                    false -> viewModel.addToFavorites()
                    true -> viewModel.removeFromFavorites()
                }
            },
            modifier = Modifier.padding(viewPadding),
            reactions = {
                MediaReactionsView(
                    viewModel = reactionsViewModel,
                    compact = true,
                    onReactionToggle = { viewModel.onInteraction() },
                    onActiveChange = { reactionsActive = it },
                    leading = {
                        RatingSeparator(
                            modifier = Modifier.padding(end = ratingItemsSpace),
                        )
                    },
                )
            },
        )
    }
}

@Composable
private fun ExpandedView(
    key: String?,
    image: String?,
    title: String?,
    subtitle: String?,
    rating: Int?,
    favorite: Boolean,
    favoriteVisible: Boolean,
    favoriteLoading: Boolean,
    dismissing: Instant?,
    modifier: Modifier = Modifier,
    dismissPaused: Boolean = false,
    onRate: (Int?) -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onMediaClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onCloseClick: () -> Unit = {},
    reactions: @Composable () -> Unit = {},
) {
    var isDraggingRate by remember { mutableStateOf(false) }
    val ratingAlphaMask: Float by animateFloatAsState(
        targetValue = if (isDraggingRate) 0.05F else 1F,
        animationSpec = tween(150),
        label = "alpha",
    )

    Box(
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = spacedBy(10.dp),
        ) {
            ImageView(
                image = image,
                height = imageHeight,
                shape = imageShape,
                shadow = imageShadow,
                modifier = Modifier.onClick(onClick = onMediaClick),
            )

            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .weight(1F)
                    .height(imageHeight)
                    .padding(vertical = 2.dp),
            ) {
                Column(
                    verticalArrangement = spacedBy(2.dp, Alignment.Bottom),
                    modifier = Modifier
                        .weight(1F, fill = false)
                        .padding(end = 42.dp)
                        .alpha(ratingAlphaMask)
                        .onClick(onClick = onMediaClick),
                ) {
                    title?.let {
                        Text(
                            text = title,
                            color = TraktTheme.colors.textPrimary,
                            style = TraktTheme.typography.cardTitle.copy(
                                fontWeight = W500,
                            ),
                            maxLines = 1,
                            overflow = Ellipsis,
                        )
                    }
                    subtitle?.let {
                        Text(
                            text = subtitle,
                            color = TraktTheme.colors.textSecondary,
                            style = TraktTheme.typography.cardSubtitle.copy(
                                fontSize = 11.sp,
                            ),
                            maxLines = 1,
                            overflow = Ellipsis,
                        )
                    }
                }

                Column(
                    verticalArrangement = spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(ratingItemsSpace),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        UserRatingBar(
                            key = key,
                            size = 22.dp,
                            spacing = 4.dp,
                            itemsSpacing = ratingItemsSpace,
                            textSpacing = 42.dp,
                            rating = rating,
                            favorite = favorite,
                            favoriteVisible = favoriteVisible,
                            favoriteLoading = favoriteLoading,
                            separatorVisible = true,
                            onRatingDrag = { isDraggingRate = it },
                            onRatingClick = { onRate(it) },
                            onRatingRemoveClick = { onRate(null) },
                            onFavoriteClick = onFavoriteClick,
                        )

                        Box(
                            modifier = Modifier
                                .weight(1F)
                                .alpha(ratingAlphaMask),
                        ) {
                            reactions()
                        }

                        ShareIconButton(
                            size = 21.dp,
                            onClick = onShareClick,
                            modifier = Modifier
                                .padding(bottom = 2.5.dp)
                                .alpha(ratingAlphaMask),
                        )
                    }
                }
            }
        }

        AutoDismissButton(
            running = dismissing != null && !isDraggingRate && !favoriteLoading && !dismissPaused,
            restartKey = dismissing,
            onDismiss = onCloseClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .alpha(ratingAlphaMask)
                .padding(top = 2.dp, end = 4.dp),
        )
    }
}

@Composable
private fun ImageView(
    image: String?,
    height: Dp,
    shape: Shape,
    shadow: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isError by rememberSaveable(image) { mutableStateOf(false) }

    if (!image.isNullOrBlank() && !isError) {
        val imageRequest = remember(image) {
            ImageRequest.Builder(context)
                .data(image)
                .crossfade(true)
                .build()
        }
        AsyncImage(
            model = imageRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onError = { isError = true },
            modifier = modifier
                .height(height)
                .aspectRatio(VerticalImageAspectRatio)
                .shadow(shadow, shape)
                .clip(shape)
                .background(color = TraktTheme.colors.placeholderContainer),
        )
    } else {
        ImageViewPlaceholder(
            height = height,
            shape = shape,
            shadow = shadow,
            modifier = modifier,
        )
    }
}

@Composable
private fun ImageViewPlaceholder(
    height: Dp,
    shape: Shape,
    shadow: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(height)
            .aspectRatio(VerticalImageAspectRatio)
            .shadow(shadow, shape)
            .clip(shape)
            .background(color = TraktTheme.colors.placeholderContainer),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_trakt_logo),
            contentDescription = null,
            tint = TraktTheme.colors.placeholderContent,
            modifier = Modifier
                .size(remember(height) { height / 2.2F })
                .align(Alignment.Center),
        )
    }
}

@Composable
private fun PreviewContainer(content: @Composable () -> Unit) {
    TraktThemePreview {
        val previewHandler = AsyncImagePreviewHandler {
            ColorImage(Color.Blue.toArgb())
        }
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
            Box(
                modifier = Modifier.padding(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .shadow(2.dp, viewShape)
                        .background(
                            color = TraktTheme.colors.navigationContainer,
                            shape = viewShape,
                        ),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun PreviewReactions(reactions: List<MediaReaction> = emptyList()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RatingSeparator(
            modifier = Modifier.padding(end = ratingItemsSpace),
        )
        MediaReactionsBadge(
            summary = MediaReactionsSummary(),
            userReactions = reactions.toImmutableList(),
            compact = true,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun RatedMoviePreview() {
    PreviewContainer {
        ExpandedView(
            key = null,
            image = "",
            title = "Lord of the Rings: The Fellowship of the Ring",
            rating = 7,
            favorite = true,
            favoriteVisible = true,
            favoriteLoading = false,
            dismissing = null,
            subtitle = "How did you like it?",
            modifier = Modifier.padding(viewPadding),
            reactions = { PreviewReactions(listOf(MediaReaction.Fire)) },
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun UnratedShowPreview() {
    PreviewContainer {
        ExpandedView(
            key = null,
            image = "",
            title = "Severance",
            rating = null,
            favorite = false,
            favoriteVisible = false,
            favoriteLoading = false,
            dismissing = null,
            subtitle = "How did you like it?",
            modifier = Modifier.padding(viewPadding),
            reactions = { PreviewReactions() },
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun SharePromptPreview() {
    PreviewContainer {
        ExpandedView(
            key = null,
            image = "",
            title = "Dune: Part Two",
            rating = 9,
            favorite = false,
            favoriteVisible = true,
            favoriteLoading = false,
            dismissing = Instant.EPOCH,
            dismissPaused = true,
            subtitle = "Who should see it next?",
            modifier = Modifier.padding(viewPadding),
            reactions = { PreviewReactions(listOf(MediaReaction.Fire)) },
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PlaceholderLoadingPreview() {
    PreviewContainer {
        ExpandedView(
            key = null,
            image = null,
            title = "Everything Everywhere All at Once: The Extended Director's Cut",
            rating = 4,
            favorite = false,
            favoriteVisible = true,
            favoriteLoading = true,
            dismissing = null,
            subtitle = "How did you like it?",
            modifier = Modifier.padding(viewPadding),
            reactions = { PreviewReactions() },
        )
    }
}
