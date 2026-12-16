package tv.trakt.trakt.core.summary.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults.buttonColors
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.DefaultShadowColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.onClickCombined
import tv.trakt.trakt.common.ui.composables.FilmProgressIndicator
import tv.trakt.trakt.common.ui.theme.colors.Shade10
import tv.trakt.trakt.common.ui.theme.colors.Shade400
import tv.trakt.trakt.common.ui.theme.colors.Shade900
import tv.trakt.trakt.core.share.shareIconRes
import tv.trakt.trakt.core.summary.helpers.Lightsaber
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.seasonal.SeasonalActionBarDecor
import tv.trakt.trakt.ui.theme.LocalSeasonalTheme
import tv.trakt.trakt.ui.theme.TraktTheme
import tv.trakt.trakt.ui.theme.model.SeasonalTheme

private val ActionsSpacing = 32.dp

// Transparent side margin inside each glyph at its rendered size, so gaps measure ink to ink.
private val BookmarkInset = 5.dp
private val ShareInset = 1.8.dp
private val MoreInset = 7.9.dp

@Composable
internal fun DetailsActions(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primaryEnabled: Boolean = true,
    secondaryVisible: Boolean = true,
    loading: Boolean = false,
    watched: Boolean = false,
    progress: Int = 0,
    watchlist: Boolean? = false,
    trailer: Boolean = false,
    lightsaber: Boolean = false,
    primaryIcon: Int = R.drawable.ic_check_2,
    onPrimaryClick: (() -> Unit)? = null,
    onSecondaryClick: (() -> Unit)? = null,
    onSecondaryLongClick: (() -> Unit)? = null,
    onTrailerClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onLightsaberToggle: ((Boolean) -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
) {
    val isLight = TraktTheme.colors.isLight
    val shape = RoundedCornerShape(100)

    val shadowColor = when (isLight) {
        true -> DefaultShadowColor.copy(alpha = 0.5F)
        false -> DefaultShadowColor.copy(alpha = 0.33F)
    }

    val progressFraction by animateFloatAsState(
        targetValue = when {
            watched || !enabled || !primaryEnabled -> 0F
            else -> progress.coerceIn(0, 100) / 100F
        },
        label = "progressFraction",
    )

    Column(
        verticalArrangement = spacedBy(20.dp),
        modifier = modifier,
    ) {
        if (lightsaber) {
            Lightsaber(
                onToggle = onLightsaberToggle,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }

        SeasonalActionBarDecor(
            shape = shape,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = TraktTheme.colors.shadowLarge,
                        shape = shape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor,
                    )
                    .background(
                        color = if (isLight) Shade10 else Shade900,
                        shape = shape,
                    )
                    .padding(
                        top = 8.dp,
                        bottom = 8.dp,
                        start = 8.5.dp,
                        end = 20.dp,
                    ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1F)
                            .height(40.dp)
                            .trackProgress(
                                fraction = progressFraction,
                                color = TraktTheme.colors.primaryButtonContainer,
                            ),
                    ) {
                        Button(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                            ),
                            shape = shape,
                            colors = buttonColors(
                                containerColor = when (watched) {
                                    true -> TraktTheme.colors.primaryButtonContainer
                                    else -> Color.Transparent
                                },
                                contentColor = when (watched) {
                                    true -> TraktTheme.colors.primaryButtonContainer
                                    else -> TraktTheme.colors.accent
                                },
                                disabledContainerColor = TraktTheme.colors.primaryButtonContainerDisabled,
                                disabledContentColor = TraktTheme.colors.primaryButtonContentDisabled,
                            ),
                            border = when (watched) {
                                true -> {
                                    null
                                }
                                else -> {
                                    when (enabled && primaryEnabled) {
                                        true -> {
                                            BorderStroke(
                                                width = 1.5.dp,
                                                color = TraktTheme.colors.primaryButtonContainer,
                                            )
                                        }
                                        else -> {
                                            null
                                        }
                                    }
                                }
                            },
                            enabled = enabled && primaryEnabled,
                            onClick = onPrimaryClick ?: {},
                        ) {
                            if (!loading) {
                                Icon(
                                    painter = painterResource(primaryIcon),
                                    tint = when {
                                        enabled && primaryEnabled -> {
                                            when (watched) {
                                                true -> TraktTheme.colors.textPrimaryOnAccent
                                                false -> TraktTheme.colors.textPrimary
                                            }
                                        }
                                        else -> {
                                            Shade400
                                        }
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(23.dp),
                                )
                            } else {
                                FilmProgressIndicator(
                                    size = 20.dp,
                                    color = Shade400,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(ActionsSpacing / 2))

                    if (secondaryVisible) {
                        Icon(
                            painter = when {
                                watchlist == true -> painterResource(R.drawable.ic_bookmark_on)
                                else -> painterResource(R.drawable.ic_bookmark_off)
                            },
                            tint = when {
                                enabled -> TraktTheme.colors.textPrimary
                                else -> TraktTheme.colors.primaryButtonContainerDisabled
                            },
                            contentDescription = null,
                            modifier = Modifier
                                .padding(horizontal = ActionsSpacing / 2 - BookmarkInset)
                                .onClickCombined(
                                    onClick = onSecondaryClick,
                                    onLongClick = onSecondaryLongClick,
                                )
                                .size(24.dp),
                        )

                        Icon(
                            painter = painterResource(R.drawable.ic_trailer),
                            tint = when {
                                enabled && trailer -> TraktTheme.colors.textPrimary
                                else -> TraktTheme.colors.primaryButtonContainerDisabled
                            },
                            contentDescription = null,
                            modifier = Modifier
                                .padding(horizontal = ActionsSpacing / 2)
                                .graphicsLayer {
                                    translationX = 1.dp.toPx()
                                }
                                .onClick(
                                    enabled = enabled && trailer,
                                    onClick = onTrailerClick ?: {},
                                )
                                .size(21.dp),
                        )
                    }

                    if (onShareClick != null) {
                        Icon(
                            painter = painterResource(shareIconRes()),
                            tint = TraktTheme.colors.textPrimary,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(horizontal = ActionsSpacing / 2 - ShareInset)
                                .onClick(onClick = onShareClick)
                                .size(22.dp),
                        )
                    }

                    Icon(
                        painter = painterResource(R.drawable.ic_more_vertical),
                        tint = when {
                            enabled -> TraktTheme.colors.textPrimary
                            else -> TraktTheme.colors.primaryButtonContainerDisabled
                        },
                        contentDescription = null,
                        modifier = Modifier
                            .padding(start = ActionsSpacing / 2 - MoreInset)
                            .onClick(
                                enabled = enabled,
                                onClick = onMoreClick ?: {},
                            )
                            .size(19.dp),
                    )
                }
            }
        }
    }
}

private fun Modifier.trackProgress(
    fraction: Float,
    color: Color,
): Modifier {
    if (fraction <= 0F) return this

    return drawBehind {
        val inset = 4.dp.toPx()
        val height = size.height - inset * 2
        val trackWidth = size.width - inset * 2
        val fillWidth = (trackWidth * fraction)
            .coerceAtLeast(height)
            .coerceAtMost(trackWidth)

        drawRoundRect(
            color = color.copy(alpha = 0.33F),
            topLeft = Offset(inset, inset),
            size = Size(fillWidth, height),
            cornerRadius = CornerRadius(height / 2),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        Column(
            verticalArrangement = spacedBy(16.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            DetailsActions(
                watched = true,
                onShareClick = {},
            )

            DetailsActions(
                watched = false,
                watchlist = true,
                lightsaber = true,
                onShareClick = {},
            )

            DetailsActions(
                watched = false,
                progress = 40,
            )

            DetailsActions(
                enabled = false,
                secondaryVisible = false,
            )

            DetailsActions(
                enabled = false,
                loading = true,
            )
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun SeasonalPreview() {
    SeasonalPreviewContent()
}

@Preview(widthDp = 400, locale = "ar")
@Composable
private fun SeasonalPreviewRtl() {
    SeasonalPreviewContent()
}

@Composable
private fun SeasonalPreviewContent() {
    Column(
        verticalArrangement = spacedBy(16.dp),
    ) {
        SeasonalTheme.entries.forEach { season ->
            TraktTheme(colors = season.darkColors) {
                CompositionLocalProvider(LocalSeasonalTheme provides season) {
                    Column(
                        verticalArrangement = spacedBy(40.dp),
                        modifier = Modifier
                            .background(TraktTheme.colors.backgroundPrimary)
                            .padding(horizontal = 16.dp, vertical = 32.dp),
                    ) {
                        DetailsActions(
                            watched = true,
                        )

                        DetailsActions(
                            watched = false,
                            watchlist = true,
                        )
                    }
                }
            }
        }
    }
}
