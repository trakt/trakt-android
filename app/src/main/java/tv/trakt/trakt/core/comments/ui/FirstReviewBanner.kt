package tv.trakt.trakt.core.comments.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.core.comments.model.commentsLanguageDisplayName
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.GhostButton
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

private const val COVER_ALPHA = 0.95F

// Same inset as CommentCard, which the banner stands in for.
private val ContentPadding = 16.dp
private val HeadingSpace = 2.dp
private val HeadingBottomSpace = 13.dp
private val ButtonIconSize = 20.dp
private val ButtonCorner = 99.dp

@Composable
internal fun FirstReviewBanner(
    language: String?,
    coverUrl: String?,
    onAddReviewClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = TraktTheme.colors.commentContainer
    val hasCover = coverUrl != null
    val textAlign = if (hasCover) TextAlign.Start else TextAlign.Center
    val languageName = remember(language) {
        commentsLanguageDisplayName(language)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = TraktTheme.colors.shadowDynamicDefault,
                shape = DefaultCardShape,
            )
            .clip(DefaultCardShape)
            .background(container),
    ) {
        if (hasCover) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(coverUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                // Cover and scrim share one layer: clipped separately, the cover bleeds through at the corners.
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer(
                        alpha = COVER_ALPHA,
                        compositingStrategy = CompositingStrategy.Offscreen,
                    )
                    .drawWithCache {
                        val scrim = Brush.verticalGradient(
                            0F to container.copy(alpha = 0F),
                            0.45F to container.copy(alpha = 0.6F),
                            0.75F to container.copy(alpha = 0.9F),
                            1F to container,
                        )
                        onDrawWithContent {
                            drawContent()
                            drawRect(scrim)
                        }
                    },
            )
        }

        Column(
            verticalArrangement = if (hasCover) Arrangement.Bottom else Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TraktTheme.size.commentCardSize)
                .padding(ContentPadding),
        ) {
            if (!hasCover) {
                Spacer(Modifier.height(HeadingBottomSpace))
            }

            Column(
                verticalArrangement = spacedBy(HeadingSpace),
                horizontalAlignment = if (hasCover) Alignment.Start else Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = HeadingBottomSpace),
            ) {
                Text(
                    text = stringResource(R.string.header_first_review),
                    style = TraktTheme.typography.heading5.copy(
                        fontSize = 17.sp,
                    ),
                    color = TraktTheme.colors.textPrimary,
                    textAlign = textAlign,
                )
                Text(
                    text = when (languageName) {
                        null -> stringResource(R.string.list_placeholder_comments)
                        else -> stringResource(R.string.list_placeholder_comments_language, languageName)
                    },
                    style = TraktTheme.typography.paragraphSmaller,
                    color = TraktTheme.colors.textSecondary,
                    textAlign = textAlign,
                )
            }

            GhostButton(
                text = stringResource(R.string.button_text_add_review),
                icon = painterResource(R.drawable.ic_comment_plus),
                iconSize = ButtonIconSize,
                fillWidth = false,
                uppercase = false,
                iconSpace = 6.dp,
                corner = ButtonCorner,
                contentColor = TraktTheme.colors.textPrimary,
                border = BorderStroke(1.dp, TraktTheme.colors.accent),
                onClick = onAddReviewClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        FirstReviewBanner(
            language = null,
            coverUrl = null,
            onAddReviewClick = {},
            modifier = Modifier.padding(TraktTheme.spacing.mainPageHorizontalSpace),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewCover() {
    TraktThemePreview {
        FirstReviewBanner(
            language = null,
            coverUrl = "",
            onAddReviewClick = {},
            modifier = Modifier.padding(TraktTheme.spacing.mainPageHorizontalSpace),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewLanguage() {
    TraktThemePreview {
        FirstReviewBanner(
            language = "de",
            coverUrl = null,
            onAddReviewClick = {},
            modifier = Modifier.padding(TraktTheme.spacing.mainPageHorizontalSpace),
        )
    }
}
