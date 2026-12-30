package tv.trakt.trakt.core.people.follow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.ui.composables.FilmProgressIndicator
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.mediacards.VerticalMediaCard
import tv.trakt.trakt.ui.components.mediacards.skeletons.VerticalMediaSkeletonCard
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.VerticalImageAspectRatio

private val CardFooterSpace = 8.dp
private val FollowButtonSize = 32.dp
private val FollowIconSize = 16.dp
private const val HIDDEN_COVER_ALPHA = 0.06F

@Composable
internal fun PersonFollowCard(
    person: Person,
    subtitle: String,
    followed: Boolean,
    modifier: Modifier = Modifier,
    hidden: Boolean = false,
    followLoading: Boolean = false,
    onClick: () -> Unit = {},
    onFollowClick: ((followed: Boolean) -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    onUndoHideClick: () -> Unit = {},
) {
    Column(
        verticalArrangement = spacedBy(CardFooterSpace),
        modifier = modifier,
    ) {
        if (hidden) {
            HiddenCover(
                onUndoClick = onUndoHideClick,
            )
        } else {
            VerticalMediaCard(
                title = person.name,
                imageUrl = person.images?.getHeadshotUrl(),
                width = Dp.Infinity,
                more = onMoreClick != null,
                onClick = onClick,
                onLongClick = { onMoreClick?.invoke() },
            )
        }

        CardFooter(
            title = person.name,
            subtitle = when {
                hidden -> stringResource(R.string.text_person_not_interested)
                else -> subtitle
            },
        ) {
            if (!hidden && (followLoading || onFollowClick != null)) {
                FollowButton(
                    followed = followed,
                    loading = followLoading,
                    onClick = { onFollowClick?.invoke(!followed) },
                )
            }
        }
    }
}

@Composable
internal fun PersonFollowCardSkeleton(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        VerticalMediaSkeletonCard(
            width = Dp.Infinity,
            chipRatio = 0.66F,
            chipSpacing = CardFooterSpace,
            secondaryChip = true,
        )

        // Empty copy of the card, so the skeleton is as tall as the card at every font size.
        Column(
            verticalArrangement = spacedBy(CardFooterSpace),
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(VerticalImageAspectRatio),
            )
            CardFooter(
                title = "",
                subtitle = "",
            )
        }
    }
}

@Composable
private fun CardFooter(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    Row(
        horizontalArrangement = SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = FollowButtonSize),
    ) {
        Column(
            verticalArrangement = spacedBy(1.dp),
            modifier = Modifier.weight(1F, fill = false),
        ) {
            Text(
                text = title,
                style = TraktTheme.typography.cardTitle,
                color = TraktTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = TraktTheme.typography.cardSubtitle,
                color = TraktTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        action()
    }
}

@Composable
private fun FollowButton(
    followed: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = modifier
            .size(FollowButtonSize)
            .onClick(enabled = !loading, onClick = onClick),
    ) {
        if (loading) {
            FilmProgressIndicator(size = FollowIconSize)
        } else {
            Icon(
                painter = painterResource(
                    when {
                        followed -> R.drawable.ic_check
                        else -> R.drawable.ic_plus
                    },
                ),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier.size(FollowIconSize),
            )
        }
    }
}

@Composable
private fun HiddenCover(
    onUndoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(10.dp, Alignment.CenterVertically),
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(VerticalImageAspectRatio)
            .background(
                color = TraktTheme.colors.textPrimary.copy(alpha = HIDDEN_COVER_ALPHA),
                shape = RoundedCornerShape(15.dp),
            ),
    ) {
        Text(
            text = stringResource(R.string.text_person_hidden),
            style = TraktTheme.typography.paragraphSmaller,
            color = TraktTheme.colors.textSecondary,
        )
        OutlinePillButton(
            text = stringResource(R.string.button_text_undo),
            onClick = onUndoClick,
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        PersonFollowCard(
            person = PreviewData.person1,
            subtitle = "Acting",
            followed = false,
            onFollowClick = {},
            onMoreClick = {},
            modifier = Modifier.width(TraktTheme.size.verticalMediaCardSize),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewFollowed() {
    TraktThemePreview {
        PersonFollowCard(
            person = PreviewData.person1,
            subtitle = "Acting",
            followed = true,
            onFollowClick = {},
            modifier = Modifier.width(TraktTheme.size.verticalMediaCardSize),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewLoading() {
    TraktThemePreview {
        PersonFollowCard(
            person = PreviewData.person1,
            subtitle = "Acting",
            followed = false,
            followLoading = true,
            modifier = Modifier.width(TraktTheme.size.verticalMediaCardSize),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewHidden() {
    TraktThemePreview {
        PersonFollowCard(
            person = PreviewData.person1,
            subtitle = "Acting",
            followed = false,
            hidden = true,
            onMoreClick = {},
            modifier = Modifier.width(TraktTheme.size.verticalMediaCardSize),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewSkeleton() {
    TraktThemePreview {
        PersonFollowCardSkeleton(
            modifier = Modifier.width(TraktTheme.size.verticalMediaCardSize),
        )
    }
}
