package tv.trakt.trakt.core.summary.ui.header.poster

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterHorizontally
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.ifOrElse
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.model.ImdbId
import tv.trakt.trakt.core.summary.ui.DetailsPoster
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktShareButton
import tv.trakt.trakt.ui.extensions.isAtLeastLarge
import tv.trakt.trakt.ui.extensions.isAtLeastMedium
import tv.trakt.trakt.ui.theme.TraktTheme

private const val RESTORED_OVERLAY_FADE_MS = 250

@Composable
fun DetailsHeaderPoster(
    modifier: Modifier = Modifier,
    imageUrl: String?,
    imagePlaceholderUrl: String?,
    accentColor: Color?,
    loading: Boolean,
    creditsCount: Int?,
    playsCount: Int?,
    watched: Boolean,
    watching: Boolean,
    personImdb: ImdbId?,
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    onShareImageClick: (() -> Unit)?,
    onWatchedClick: () -> Unit,
    topRightContent: (@Composable () -> Unit)? = null,
    extraRightColumn: @Composable () -> Unit = {},
    extraRightColumnAtBottom: Boolean = false,
    posterOverlay: (@Composable (onReady: (Boolean) -> Unit) -> Unit)? = null,
) {
    val windowClass = currentWindowAdaptiveInfo().windowSizeClass

    var animatedEnter by rememberSaveable { mutableStateOf(false) }
    val animatedAlpha = animateFloatAsState(
        targetValue = if (animatedEnter) 1F else 0F,
        animationSpec = tween(500),
    )
    val animatedTranslation by animateDpAsState(
        targetValue = if (animatedEnter) 0.dp else (2).dp,
        animationSpec = tween(500),
    )

    LaunchedEffect(Unit) {
        if (!animatedEnter) {
            animatedEnter = true
        }
    }

    Column(
        verticalArrangement = spacedBy(16.dp),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = spacedBy(0.dp, CenterHorizontally),
            verticalAlignment = Alignment.Top,
            modifier = Modifier.ifOrElse(
                extraRightColumnAtBottom,
                isTrue = Modifier.height(IntrinsicSize.Min),
                isFalse = Modifier,
            ),
        ) {
            val posterSpace = TraktTheme.spacing.detailsHeaderHorizontalSpace

            Column(
                modifier = Modifier
                    .width(posterSpace)
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_back_arrow),
                    tint = TraktTheme.colors.textPrimary,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 20.dp)
                        .size(24.dp)
                        .onClick(onClick = onBackClick),
                )
            }

            Box(
                modifier = Modifier.weight(1F, false),
            ) {
                val posterModifier = remember(windowClass) {
                    Modifier
                        .ifOrElse(
                            windowClass.isAtLeastMedium(),
                            isTrue = when {
                                windowClass.isAtLeastLarge() -> Modifier.width(256.dp)
                                else -> Modifier.width(328.dp)
                            },
                            isFalse = Modifier,
                        )
                }

                var overlayReady by remember { mutableStateOf(false) }
                var overlayRevealed by rememberSaveable { mutableStateOf(false) }
                val overlayAlpha = remember { Animatable(0F) }

                LaunchedEffect(overlayReady) {
                    val overlaySpec = tween<Float>(1200, easing = FastOutSlowInEasing)
                    when {
                        !overlayReady -> {
                            overlayAlpha.animateTo(0F, overlaySpec)
                        }

                        overlayRevealed -> {
                            overlayAlpha.animateTo(1F, tween(RESTORED_OVERLAY_FADE_MS))
                        }

                        else -> {
                            overlayRevealed = true
                            overlayAlpha.animateTo(1F, overlaySpec)
                        }
                    }
                }

                DetailsPoster(
                    imageUrl = imageUrl,
                    imagePlaceholderUrl = imagePlaceholderUrl,
                    imageAlpha = if (overlayReady && overlayAlpha.value == 1F) 0F else animatedAlpha.value,
                    imageOffsetY = animatedTranslation,
                    color = accentColor,
                    modifier = posterModifier,
                )

                if (posterOverlay != null) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                alpha = animatedAlpha.value * overlayAlpha.value
                                translationY = animatedTranslation.toPx()
                            },
                    ) {
                        posterOverlay { overlayReady = it }
                    }
                }

                this@Row.AnimatedVisibility(
                    visible = !loading,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer {
                            translationY = 8.5.dp.toPx()
                        },
                ) {
                    PosterChipsGroup(
                        creditsCount = creditsCount ?: 0,
                        playsCount = playsCount ?: 0,
                        watched = watched,
                        watching = watching,
                        personImdb = personImdb,
                        onWatchedChipClick = onWatchedClick,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .width(posterSpace)
                    .ifOrElse(
                        extraRightColumnAtBottom,
                        isTrue = Modifier.fillMaxHeight(),
                        isFalse = Modifier,
                    )
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                topRightContent?.let {
                    Box(
                        modifier = Modifier.padding(start = 20.dp, bottom = 18.dp),
                    ) {
                        it()
                    }
                }

                TraktShareButton(
                    onShareLinkClick = onShareClick,
                    onShareImageClick = onShareImageClick,
                    modifier = Modifier.padding(start = 20.dp),
                )

                if (extraRightColumnAtBottom) {
                    Spacer(modifier = Modifier.weight(1F))
                }

                extraRightColumn.invoke()
            }
        }
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
    locale = "us",
)
@Composable
private fun Preview() {
    TraktTheme {
        DetailsHeaderPoster(
            imageUrl = null,
            imagePlaceholderUrl = null,
            accentColor = TraktTheme.colors.accent,
            loading = false,
            creditsCount = 3,
            playsCount = 1,
            watched = false,
            watching = false,
            personImdb = null,
            onBackClick = {},
            onShareClick = {},
            onShareImageClick = {},
            onWatchedClick = {},
            modifier = Modifier
                .padding(bottom = 9.dp),
        )
    }
}

@Preview(
    device = "id:pixel_tablet",
    showBackground = true,
    backgroundColor = 0xFF131517,
    locale = "us",
)
@Composable
private fun Preview2() {
    TraktTheme {
        DetailsHeaderPoster(
            imageUrl = null,
            imagePlaceholderUrl = null,
            accentColor = TraktTheme.colors.accent,
            loading = false,
            creditsCount = 3,
            playsCount = 1,
            watched = false,
            watching = false,
            personImdb = null,
            onBackClick = {},
            onShareClick = {},
            onShareImageClick = {},
            onWatchedClick = {},
            modifier = Modifier
                .padding(bottom = 9.dp),
        )
    }
}
