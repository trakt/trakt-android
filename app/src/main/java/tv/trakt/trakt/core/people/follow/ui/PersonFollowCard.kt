package tv.trakt.trakt.core.people.follow.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.ui.theme.colors.Purple300
import tv.trakt.trakt.common.ui.theme.colors.Shade940
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.mediacards.VerticalMediaCard
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.VerticalImageAspectRatio

private val CoverButtonTapSize = 44.dp
private const val COVER_BUTTON_ALPHA = 0.76F
private const val HIDDEN_COVER_ALPHA = 0.06F

@Composable
internal fun PersonFollowCard(
    person: Person,
    subtitle: String,
    followed: Boolean,
    modifier: Modifier = Modifier,
    hidden: Boolean = false,
    onClick: () -> Unit = {},
    onFollowClick: (followed: Boolean) -> Unit = {},
    onHideClick: ((hidden: Boolean) -> Unit)? = null,
) {
    Column(
        verticalArrangement = spacedBy(8.dp),
        modifier = modifier,
    ) {
        Box {
            if (hidden) {
                HiddenCover(
                    onUndoClick = { onHideClick?.invoke(false) },
                )
            } else {
                VerticalMediaCard(
                    title = person.name,
                    imageUrl = person.images?.getHeadshotUrl(),
                    width = Dp.Infinity,
                    more = false,
                    onClick = onClick,
                )

                if (onHideClick != null && !followed) {
                    CoverButton(
                        iconRes = R.drawable.ic_close,
                        iconSize = 12.dp,
                        size = 28.dp,
                        onClick = { onHideClick(true) },
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }

                CoverButton(
                    iconRes = when {
                        followed -> R.drawable.ic_check
                        else -> R.drawable.ic_person_add
                    },
                    iconSize = if (followed) 14.dp else 18.dp,
                    iconTint = if (followed) Purple300 else Color.White,
                    size = 30.dp,
                    onClick = { onFollowClick(!followed) },
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }

        Column(verticalArrangement = spacedBy(1.dp)) {
            Text(
                text = person.name,
                style = TraktTheme.typography.cardTitle,
                color = TraktTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = when {
                    hidden -> stringResource(R.string.text_person_not_interested)
                    else -> subtitle
                },
                style = TraktTheme.typography.cardSubtitle,
                color = TraktTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CoverButton(
    @DrawableRes iconRes: Int,
    iconSize: Dp,
    size: Dp,
    modifier: Modifier = Modifier,
    iconTint: Color = Color.White,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(CoverButtonTapSize)
            .onClick(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .background(Shade940.copy(alpha = COVER_BUTTON_ALPHA), CircleShape),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize),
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
            onHideClick = {},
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
            onHideClick = {},
            modifier = Modifier.width(TraktTheme.size.verticalMediaCardSize),
        )
    }
}
