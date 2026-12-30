package tv.trakt.trakt.core.comments.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import tv.trakt.trakt.LocalStartAuthorization
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.core.auth.model.LoginSource
import tv.trakt.trakt.core.comments.model.commentsLanguageDisplayName
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.buttons.GhostButton
import tv.trakt.trakt.ui.theme.DefaultCardShape
import tv.trakt.trakt.ui.theme.TraktTheme

// Same inset as CommentCard, which the banner stands in for.
private val ContentPadding = 16.dp
private val HeadingSpace = 4.dp
private val ButtonIconSize = 20.dp
private val ButtonCorner = 12.dp

private val CoverScrimStops = listOf(
    0F to 1F,
    0.3F to 0.94F,
    0.55F to 0.74F,
    0.85F to 0.4F,
    1F to 0.36F,
)

@Composable
internal fun FirstReviewBanner(
    language: String?,
    coverUrl: String?,
    authenticated: Boolean,
    onAddReviewClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val startAuthorization = LocalStartAuthorization.current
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
            .background(TraktTheme.colors.commentContainer),
    ) {
        if (coverUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(coverUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        coverScrim(
                            color = TraktTheme.colors.commentContainer,
                            mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl,
                        ),
                    ),
            )
        }

        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TraktTheme.size.commentCardSize)
                .padding(ContentPadding),
        ) {
            Column(
                verticalArrangement = spacedBy(HeadingSpace),
                modifier = Modifier.padding(bottom = ContentPadding),
            ) {
                Text(
                    text = stringResource(R.string.header_first_review),
                    style = TraktTheme.typography.heading5,
                    color = TraktTheme.colors.textPrimary,
                )
                Text(
                    text = when (languageName) {
                        null -> stringResource(R.string.list_placeholder_comments)
                        else -> stringResource(R.string.list_placeholder_comments_language, languageName)
                    },
                    style = TraktTheme.typography.paragraphSmall,
                    color = TraktTheme.colors.textSecondary,
                )
            }

            GhostButton(
                text = stringResource(
                    when {
                        authenticated -> R.string.button_text_add_review
                        else -> R.string.button_text_join_trakt
                    },
                ),
                icon = when {
                    authenticated -> painterResource(R.drawable.ic_comment_plus)
                    else -> null
                },
                iconSize = ButtonIconSize,
                fillWidth = false,
                corner = ButtonCorner,
                contentColor = TraktTheme.colors.textPrimary,
                border = BorderStroke(1.dp, TraktTheme.colors.accent),
                onClick = {
                    when {
                        authenticated -> onAddReviewClick()
                        else -> startAuthorization(LoginSource.Reviews)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun coverScrim(
    color: Color,
    mirrored: Boolean,
): Brush {
    val stops = CoverScrimStops.map { (offset, alpha) ->
        (if (mirrored) 1F - offset else offset) to color.copy(alpha = alpha)
    }
    return Brush.horizontalGradient(
        *stops.sortedBy { it.first }.toTypedArray(),
    )
}

@PreviewTraktLightDark
@Composable
private fun PreviewSignedIn() {
    TraktThemePreview {
        FirstReviewBanner(
            language = null,
            coverUrl = null,
            authenticated = true,
            onAddReviewClick = {},
            modifier = Modifier.padding(TraktTheme.spacing.mainPageHorizontalSpace),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewSignedOut() {
    TraktThemePreview {
        FirstReviewBanner(
            language = "de",
            coverUrl = null,
            authenticated = false,
            onAddReviewClick = {},
            modifier = Modifier.padding(TraktTheme.spacing.mainPageHorizontalSpace),
        )
    }
}
