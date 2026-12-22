@file:OptIn(ExperimentalMaterial3Api::class)

package tv.trakt.trakt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults.rememberTooltipPositionProvider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.rememberYearsFormat
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.userprofile.sections.match.ui.UserMatchPill
import tv.trakt.trakt.core.userprofile.sections.match.ui.UserMatchPreviewData
import tv.trakt.trakt.core.vipveteran.model.LocalUserTierState
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.usertier.UserAvatar
import tv.trakt.trakt.ui.components.usertier.UserTierTag
import tv.trakt.trakt.ui.components.usertier.accentColor
import tv.trakt.trakt.ui.theme.TraktTheme

internal val AvatarSize = 64.dp

private val TooltipShape = RoundedCornerShape(8.dp)

private val VipBadgeShine = Brush.linearGradient(
    0F to Color.White.copy(alpha = 0.3F),
    0.6F to Color.Transparent,
    1F to Color.Black.copy(alpha = 0.12F),
)

@Composable
internal fun UserHeaderRow(
    user: User,
    modifier: Modifier = Modifier,
    avatarBadge: (@Composable BoxScope.() -> Unit)? = null,
    onAvatarClick: (() -> Unit)? = null,
    vipYearsTooltip: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    val tier = LocalUserTierState.current.tierOf(user)

    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = CenterVertically,
            horizontalArrangement = spacedBy(12.dp),
            modifier = Modifier
                .weight(1F, false)
                .padding(end = 16.dp),
        ) {
            VipYearsTooltip(
                user = user,
                enabled = vipYearsTooltip && onAvatarClick == null,
            ) { onVipClick ->
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier.onClick(enabled = onAvatarClick != null || onVipClick != null) {
                        when {
                            onAvatarClick != null -> onAvatarClick()
                            else -> onVipClick?.invoke()
                        }
                    },
                ) {
                    HeaderAvatar(user = user)
                    when {
                        avatarBadge != null -> {
                            avatarBadge()
                        }
                        tier != null -> {
                            UserTierTag(
                                tier = tier,
                                isDirector = user.isDirector,
                                maxWidth = AvatarSize,
                            )
                        }
                        user.isAnyVip || user.isDirector -> {
                            VipAvatarBadge(user)
                        }
                    }
                }
            }

            TraktHeader(
                title = user.displayName,
                subtitle = remember(user) {
                    user.location?.takeIf { it.isNotBlank() }
                },
            )
        }

        trailing()
    }
}

@Composable
private fun VipYearsTooltip(
    user: User,
    enabled: Boolean,
    content: @Composable (onClick: (() -> Unit)?) -> Unit,
) {
    val years = user.vipYears?.takeIf { enabled && user.isAnyVip && it >= 0 }
    val scope = rememberCoroutineScope()
    val tooltipState = rememberTooltipState(isPersistent = true)

    TooltipBox(
        state = tooltipState,
        positionProvider = rememberTooltipPositionProvider(
            positioning = TooltipAnchorPosition.Below,
        ),
        tooltip = {
            if (years != null) {
                Text(
                    text = listOf(
                        stringResource(R.string.tag_text_vip),
                        when (years) {
                            0 -> "<${1.rememberYearsFormat()}"
                            else -> years.rememberYearsFormat()
                        },
                    ).joinToString("  •  "),
                    style = TraktTheme.typography.meta,
                    color = TraktTheme.colors.tooltipContent,
                    modifier = Modifier
                        .background(TraktTheme.colors.tooltipContainer, TooltipShape)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        },
        // Focusable so a tap on the avatar while shown only dismisses instead of also reopening.
        focusable = true,
        enableUserInput = false,
    ) {
        content(
            years?.let {
                {
                    when {
                        tooltipState.isVisible -> tooltipState.dismiss()
                        else -> scope.launch { tooltipState.show() }
                    }
                }
            },
        )
    }
}

@Composable
private fun HeaderAvatar(user: User) {
    val badgeColor = vipBadgeColor(user)
    val borderColor = remember(user, badgeColor) {
        when (user.isAnyVip) {
            true -> badgeColor
            else -> Color.White
        }
    }

    UserAvatar(
        user = user,
        borderWidth = 3.dp,
        borderColor = borderColor,
        animated = true,
        modifier = Modifier.size(AvatarSize),
    )
}

@Composable
internal fun vipBadgeColor(user: User): Color {
    return LocalUserTierState.current.tierOf(user).accentColor(TraktTheme.colors.isLight)
}

@Composable
private fun VipAvatarBadge(user: User) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(2.dp, Alignment.CenterHorizontally),
        modifier = Modifier
            .widthIn(min = 36.dp, max = AvatarSize)
            .graphicsLayer {
                translationY = size.height / 8
            }
            .shadow(
                elevation = TraktTheme.colors.shadowDynamicSmall,
                shape = RoundedCornerShape(100),
            )
            .background(
                vipBadgeColor(user),
                RoundedCornerShape(100),
            )
            .background(
                VipBadgeShine,
                RoundedCornerShape(100),
            )
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Text(
            text = when {
                user.isDirector -> stringResource(R.string.translated_value_job_director)
                user.isVip -> stringResource(R.string.tag_text_vip)
                else -> ""
            }.uppercase(),
            color = TraktTheme.colors.textPrimaryOnAccent,
            style = TraktTheme.typography.meta.copy(
                fontSize = 12.sp,
                letterSpacing = 0.03.sp,
            ),
            maxLines = 1,
            overflow = Ellipsis,
            autoSize = TextAutoSize.StepBased(
                maxFontSize = 12.sp,
                minFontSize = 8.sp,
                stepSize = 0.5.sp,
            ),
            modifier = Modifier.weight(1F, false),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        UserHeaderRow(
            user = PreviewData.user1.copy(
                location = "Some Location",
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewVip() {
    TraktThemePreview {
        UserHeaderRow(
            user = PreviewData.user1.copy(
                location = "Some Location",
                isVip = true,
                vipYears = 3,
                isDirector = true,
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewPill() {
    TraktThemePreview {
        UserHeaderRow(
            user = PreviewData.user1.copy(
                location = "Some Location",
            ),
            trailing = {
                UserMatchPill(
                    match = UserMatchPreviewData.match,
                )
            },
        )
    }
}
